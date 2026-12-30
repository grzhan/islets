package dev.goldpulse

import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import kotlin.math.*

// Supply the production school poses to check-reef.cjs, which intersects
// vertex probes from the actual models with the reef and its moving joints.
fun main(args:Array<String>) {
    val count=args.getOrNull(1)?.toInt()?:12
    var rush=0f
    var roll=0f
    var copies=0
    val rate=25
    val dt=1f/rate
    val out=DataOutputStream(BufferedOutputStream(File(args[0]).outputStream()))
    out.use {
        for(i in 0 until count){
            val s=ReefSchool()
            val origin=10f+i*13.716f
            var age=99f
            var release=99f
            var feed=-60f
            var drop:Float?=null
            val last=Array(5){FloatArray(4)}
            var contact=false
            val label=i%8
            val direction=if(i/8%2==0)1f else -1f
            for(j in 0..359){
                val t=j*dt
                val x=direction*when(label){
                    1,5->-4.41f
                    2,6->4.41f
                    3->4.42f*sin(t*2.78f)
                    7->.116f
                    else->4.39f*cos(t*1.064f)
                }
                val y=when(i/3%4){
                    1->-2.15f
                    2->2.15f
                    else->1.79f*cos(t*1.89f)
                }
                val z=if(i%3!=1)2.017f else -2.017f
                val hit=j in 6..172 && (label!=7 || j%41<14)
                if(hit&&!contact)age=0f
                contact=hit
                age+=dt
                release=if(hit)0f else release+dt
                if(j==174 || label in 4..7 && (j==89||j==123||j==222||j==187)){
                    feed=origin+t
                    drop=x
                }
                s.advance(origin+t,feed,drop,hit,age,release,x,y,z)
                for((index,f) in s.fish.withIndex()){
                    val h=last[index]
                    if(j!=0){
                        val dist=sqrt((f.x-h[0]).pow(2)+(f.y-h[1]).pow(2)+(f.z-h[2]).pow(2))
                        val turn=abs(atan2(sin(f.yaw-h[3]),cos(f.yaw-h[3])))
                        rush=max(rush,dist)
                        roll=max(roll,turn)
                    }
                    h[0]=f.x;h[1]=f.y;h[2]=f.z;h[3]=f.yaw
                }
                if(j%2==0){
                    it.writeFloat(origin+t)
                    for(f in s.fish){
                        it.writeFloat(f.x);it.writeFloat(f.y);it.writeFloat(f.z)
                        it.writeFloat(f.yaw);it.writeFloat(f.pitch);it.writeFloat(f.tail)
                        it.writeFloat(f.wave);it.writeFloat(f.gape)
                    }
                    copies++
                }
            }
        }
    }
    check(rush<.214f && roll<.159f){"Discontinuity at 25 Hz. Max step $rush, max yaw $roll"}
    println("Native simulation $copies poses. Max step $rush, max yaw $roll")
}
