// Assemble a Pages commit from tracked files only. No checkout, branch change,
// staging or network access. Print the SHA for a normal, fast-forward git push.
const { execFileSync } = require('node:child_process')
const path = require('node:path')
const assert = require('node:assert/strict')
const cwd = path.join(__dirname, '../..')
const git = (args, input) => execFileSync('git', args, { cwd, input, encoding: 'utf8' }).trimEnd()
function entries(source, paths) {
  const lines = git(['ls-tree', source, '--', ...paths]).split('\n')
  assert.deepEqual(lines.map(line => line.split('\t')[1]).sort(), [...paths].sort(), 'Missing ' + source + ' inputs')
  return lines
}
function tree(lines) {
  return git(['mktree'], lines.join('\n') + '\n')
}
const source = git(['rev-parse', '--verify', 'HEAD'])
const media = tree(entries(source + ':docs/media', ['banner.png', 'weather.webp', 'gold.webp', 'group.webp']))
const root = tree([
  ...entries(source + ':docs', ['.nojekyll', 'index.html', 'site']),
  ...entries(source, ['LICENSE', 'NOTICE']),
  '040000 tree ' + media + '\tmedia'
])
const ref = 'refs/remotes/origin/gh-pages'
const parent = git(['for-each-ref', '--format=%(objectname)', '--count=1', ref])
if (parent && git(['rev-parse', parent + '^{tree}']) === root) {
  console.log(parent)
} else {
  const parents = parent ? ['-p', parent] : []
  console.log(git(['commit-tree', root, ...parents, '-m', 'Publish Islets component gallery from ' + source.slice(0, 12)]))
}
