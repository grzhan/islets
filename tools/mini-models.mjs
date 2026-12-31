/**
 * Build one compressed object per miniature. Only "publish" writes to OSS.
 * Publish installs the catalog after verifying every object over public HTTPS.
 * Verify audits the shipped production catalog without editing it.
 */
import { createHash } from 'node:crypto';
import { execFile } from 'node:child_process';
import { promisify, parseArgs } from 'node:util';
import { gzipSync, gunzipSync } from 'node:zlib';
import { readFile, writeFile, mkdir, readdir, rename, stat } from 'node:fs/promises';
import { dirname, resolve, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { setTimeout as delay } from 'node:timers/promises';

const {values,positionals}=parseArgs({
    allowPositionals:true,
    options:{
        willow:{type:'string'},profile:{type:'string'},config:{type:'string'},
        cli:{type:'string'},canary:{type:'boolean',default:false},
    }
});
const [command]=positionals;
const root=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const stage=join(root,'build','model-cdn');
const source=join(root,'app','src','main','assets','models');
const objects=join(stage,'objects');
const catalog='mini-models-v1.tsv';
const prefix='releases/islets/models/v1/';
const cacheControl='public, max-age=31536000, immutable';
const type='application/octet-stream';
const hash=(b,algo='sha256')=>createHash(algo).update(b).digest('hex');
const encodedName=item=>item.wireHash+'.bin';
const environment=values.canary?'uat':'prod';
const published=join(root,'app','model-cdn',catalog);
const staged=join(stage,'catalog',catalog);
const run=promisify(execFile);
const validName=/^(11[124568]_0|113_[0-3]|117_[0-4]|12[45]_0)\.glb$/;

function ensure(ok,message){
    if(!ok)throw new Error(message);
}
async function replaceFile(path,bytes){
    await mkdir(dirname(path),{recursive:true});
    const tmp=path+'.tmp-'+process.pid;
    await writeFile(tmp,bytes);
    await rename(tmp,path);
}
async function config(){
    const willow=values.willow||process.env.ISLETS_WILLOW;
    ensure(willow,'Pass --willow <willow-ai directory> to select the deployment configuration.');
    const presets=JSON.parse(await readFile(join(willow,'deploy','aliyun','environments.json'),'utf8'));
    const cfg=presets[environment];
    ensure(cfg?.assetOrigin===(values.canary?'https://static-canary.willow-ai.cc':'https://static.willow-ai.cc') &&
        cfg.region==='cn-shanghai' && new RegExp('^willow-frontend-'+environment+'-[0-9]+$').test(cfg.bucket),
        'Unexpected Willow OSS/CDN target. Check deploy/aliyun/environments.json.');
    return cfg;
}
async function names(){
    const list=(await readdir(source,{withFileTypes:true})).filter(f=>f.isFile()&&f.name.endsWith('.glb'))
        .map(f=>f.name).sort();
    ensure(list.length===17 && list.every(name=>validName.test(name)), 'Unexpected miniature roster.');
    return list;
}
async function pack(base){
    await mkdir(objects,{recursive:true});
    const lines=[base];let total=0,sent=0;
    for(const name of await names()){
        const glb=await readFile(join(source,name));
        ensure(glb.length>=12&&glb.length<=64*1024*1024&&glb.toString('ascii',0,4)==='glTF'&&
            glb.readUInt32LE(4)===2&&glb.readUInt32LE(8)===glb.length,
            'Invalid GLB: '+name);
        const bytes=gzipSync(glb,{level:9});
        const item={wireHash:hash(bytes)};
        const path=join(objects,encodedName(item));
        if(!await stat(path).then(s=>s.size===bytes.length,()=>false) || hash(await readFile(path))!==item.wireHash)
            await replaceFile(path,bytes);
        lines.push([name,glb.length,hash(glb),bytes.length,item.wireHash].join('\t'));
        total+=glb.length;sent+=bytes.length;
        console.log('Packed '+name+' '+glb.length+' -> '+bytes.length);
    }
    await replaceFile(staged,lines.join('\n')+'\n');
    console.log((lines.length-1)+' variants: '+total+' raw bytes, '+sent+' CDN bytes.');
}
async function readCatalog(path,base,checkPacked){
    const text=await readFile(path,'utf8');
    const [url,...lines]=text.trim().split(/\r?\n/);
    const files=await names();
    ensure(base===url && files.length===lines.length,'Catalog origin or roster mismatch.');
    const items=[];
    for(const [i,line] of lines.entries()){
        const [name,size,rawHash,compressed,wireHash,...extra]=line.split('\t');
        ensure(!extra.length&&name===files[i]&&validName.test(name)&&/^[0-9a-f]{64}$/.test(wireHash),
            'Unexpected catalog entry.');
        const raw=await readFile(join(source,name));
        ensure(Number(size)===raw.length&&rawHash===hash(raw),'Run pack after modifying '+name);
        ensure(Number.isSafeInteger(+compressed)&&+compressed>0&&+compressed<=raw.length,
            'Invalid compressed size: '+name);
        const item={name,rawHash,size:Number(size),wireHash,compressed:Number(compressed)};
        if(checkPacked) {
            const bytes=await readFile(join(objects,encodedName(item)));
            validate(item,bytes);
            item.md5=hash(bytes,'md5');
        }
        items.push(item);
    }
    return {items,text};
}
function validate(item,bytes){
    ensure(bytes.length===item.compressed&&hash(bytes)===item.wireHash,'Compressed hash mismatch: '+item.name);
    const raw=gunzipSync(bytes,{maxOutputLength:item.size});
    ensure(raw.length===item.size&&hash(raw)===item.rawHash,'GLB mismatch: '+item.name);
}
async function runCli(args){
    const cfg=values.config?['--config-path',resolve(values.config)]:[];
    const profile=values.profile||process.env.ALIYUN_PROFILE;
    ensure(profile,'Select an authenticated local --profile, never pass keys on the command line.');
    try {
        const r=await run(values.cli||process.env.ALIYUN_BIN||'aliyun',
            ['--profile',profile,...cfg,'ossutil',...args],
            {windowsHide:true,timeout:180000,maxBuffer:2**20});
        return args[0]==='version'||!r.stdout.trim()?{}:JSON.parse(r.stdout);
    } catch(e){
        // Never echo CLI output. It may contain private profile details.
        const info=String(e.stdout||'')+' '+String(e.stderr||'');
        const code=info.match(/\b(NoSuchKey|FileAlreadyExists|ObjectAlreadyExists|AccessDenied|Forbidden|InvalidAccessKeyId|SecurityTokenExpired|InvalidSecurityToken|SignatureDoesNotMatch|InvalidArgument|InvalidRegion|NoSuchBucket|NoSuchProfile|InvalidProfile)\b/i)?.[1] ||
            (e.killed?'Timeout':e.code==='ENOENT'?'Missing CLI':'CLI error');
        throw Object.assign(new Error('OSS '+args.slice(0,2).join(' ')+' failed ('+code+').'),{code});
    }
}
async function upload(cfg,item){
    const key=prefix+encodedName(item);
    const flags=['--region',cfg.region,'--bucket',cfg.bucket,'--key',key,'--output-format','json'];
    async function head(){
        const response=await runCli(['api','head-object',...flags]);
        return Object.fromEntries(Object.entries(response.Header||{}).map(([k,v])=>[k.toLowerCase(),Array.isArray(v)?v[0]:v]));
    }
    let h;
    try{h=await head()}catch(e){if(e.code!=='NoSuchKey')throw e}
    if(!h){
        try {
            await runCli(['api','put-object',...flags,'--body','file://'+join(objects,encodedName(item)),
                '--content-type',type,'--cache-control',cacheControl,'--metadata','sha256='+item.wireHash,'--forbid-overwrite']);
        }catch(e){if(!['FileAlreadyExists','ObjectAlreadyExists'].includes(e.code))throw e}
        h=await head();
    }
    ensure(Number(h['content-length'])===item.compressed&&h['x-oss-meta-sha256']===item.wireHash&&
        h['content-type']===type&&h['cache-control']===cacheControl&&
        h.etag?.replaceAll('"','').toLowerCase()===item.md5,'OSS response mismatch for '+item.name);
    console.log('OSS verified '+item.name);
}
async function checkPublic(base,item){
    const url=base+encodedName(item);
    for(let attempt=1;;attempt++){
        try{
            const res=await fetch(url,{headers:{'Accept-Encoding':'identity'},redirect:'error',signal:AbortSignal.timeout(150000)});
            ensure(res.status===200&&(!res.headers.has('content-length')||Number(res.headers.get('content-length'))===item.compressed),
                'CDN response '+res.status+' or size mismatch for '+item.name);
            const chunks=[];let received=0;
            for await(const part of res.body){
                received+=part.length;
                ensure(received<=item.compressed,'Oversized CDN response.');
                chunks.push(part);
            }
            validate(item,Buffer.concat(chunks));
            console.log('CDN verified '+item.name);
            return;
        }catch(e){
            if(attempt===3)throw e;
            await delay(attempt*2500);
        }
    }
}
async function parallel(items,action){
    let next=0,failed;
    await Promise.all(Array.from({length:3},async()=>{
        while(!failed && next<items.length){
            try{await action(items[next++])}catch(e){failed=e}
        }
    }));
    if(failed)throw failed;
}
async function main(){
    ensure(positionals.length===1&&['pack','check','publish','verify'].includes(command),
        'Use pack | check | publish | verify --willow <directory> [--profile name] [--cli path] [--config path] [--canary].');
    const auditing=command==='verify'&&!values.canary;
    const cfg=auditing&&!values.willow&&!process.env.ISLETS_WILLOW?
        {assetOrigin:'https://static.willow-ai.cc'}:await config();
    const base=cfg.assetOrigin+'/'+prefix;
    if(command==='pack')await pack(base);
    const {items,text}=await readCatalog(auditing?published:staged,base,command!=='verify');
    if(command==='pack'||command==='check'){
        console.log('Verified all staged models against source.');
        return;
    }
    if(command==='publish'){
        await runCli(['version']);
        // Probe a single object before sending any other data.
        await upload(cfg,items[0]);
        await parallel(items.slice(1),item=>upload(cfg,item));
    }
    await parallel(items,item=>checkPublic(base,item));
    await replaceFile(join(stage,'verified-'+environment+'.json'),JSON.stringify({
        base,catalogSha256:hash(text),checkedAt:new Date().toISOString(),objects:items.length
    },null,2)+'\n');
    if(values.canary)console.log('Canary verified. Production settings unchanged.');
    else if(auditing)console.log('Published catalog and all production CDN objects verified.');
    else {
        await replaceFile(published,text);
        console.log('Production catalog verified and activated for Release.');
    }
}
main().catch(e=>{console.error(e.message);process.exitCode=1});
