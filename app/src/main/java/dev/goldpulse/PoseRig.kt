package dev.goldpulse

import kotlin.math.*

// Joint angles in the parent's frame. +X bends knees back, -X raises elbows forward.
internal class PoseRig {
    companion object {
        val joints=listOf("Plinth","Body","Head","LArm","LElbow","RArm","RElbow","LHip","LKnee","RHip","RKnee",
            "LHand","RHand","LFoot","RFoot")
        val names=listOf("站立","招手","奔跑","伸展","踢腿","思考","平衡","投掷","迎风")
        val durations=listOf(0,30,60,300)
    }
    val x=FloatArray(joints.size)
    val y=FloatArray(joints.size)
    val z=FloatArray(joints.size)
    var yaw=0f
    var pose=0
        private set
    private var strokeStart=Tip(0f,0f,0f)
    private var x0=0f
    private var y0=0f
    private var z0=0f
    private var yaw0=0f
    init{select(0)}
    fun select(n:Int){
        pose=Math.floorMod(n,names.size)
        x.fill(0f);y.fill(0f);z.fill(0f)
        fun joint(i:Int,pitch:Int,turn:Int,roll:Int){
            x[i]=pitch.toFloat();y[i]=turn.toFloat();z[i]=roll.toFloat()
        }
        joint(3,4,0,-11);joint(5,4,0,11);joint(4,-17,0,2);joint(6,-17,0,-2)
        joint(13,0,-8,0);joint(14,0,8,0)
        when(pose){
            1->{
                joint(1,0,7,4);joint(2,0,-9,-9);joint(5,0,0,102)
                joint(6,-12,0,66);joint(12,0,-76,-10);joint(7,0,0,-10);joint(13,6,-8,10)
            }
            2->{
                joint(1,21,13,0);joint(2,-17,-18,0)
                joint(3,-55,8,-14);joint(4,-72,0,0);joint(5,54,0,12);joint(6,-69,0,0)
                joint(7,29,0,-6);joint(8,69,0,0);joint(9,-68,0,6);joint(10,63,0,0)
                joint(13,23,0,0);joint(14,5,0,0)
            }
            3->{
                joint(1,0,0,15);joint(2,-18,-10,0)
                joint(3,0,0,-145);joint(5,0,0,145);joint(4,-6,0,-10);joint(6,-6,0,10)
                joint(9,0,0,17);joint(14,12,0,-17)
            }
            4->{
                joint(9,-87,0,0);joint(10,10,0,0);joint(3,0,0,-82);joint(5,0,0,70)
                joint(1,-12,-10,0);joint(2,18,10,0);joint(14,25,0,0)
            }
            5->{
                joint(1,9,0,0);joint(2,16,14,0);joint(5,-35,0,-7)
                joint(6,-140,0,-26);joint(3,-25,0,-10);joint(4,-92,0,78)
                joint(11,-10,0,13);joint(12,-30,0,8)
            }
            6->{
                joint(1,55,0,0);joint(2,-32,0,0);joint(7,70,0,0);joint(13,28,0,0)
                joint(3,0,0,-86);joint(5,0,0,86);joint(4,-5,0,0);joint(6,-5,0,0)
            }
            7->{
                joint(3,-75,0,-13);joint(5,8,28,86);joint(6,-74,0,75)
                joint(1,-8,12,-12);joint(2,12,-29,0)
                joint(7,-47,0,-7);joint(8,61,0,0);joint(13,12,0,0)
            }
            8->{
                joint(1,-5,9,-8);joint(2,-17,35,-9)
                joint(3,34,-8,-61);joint(4,-17,0,23);joint(11,-12,0,12)
                joint(5,16,3,119);joint(6,-12,12,32);joint(12,-20,-30,-17)
                joint(7,17,0,-24);joint(8,24,0,0);joint(13,21,0,0);joint(14,0,0,0)
            }
        }
    }
    fun begin(p:Tip,index:Int){
        strokeStart=p;x0=x[index];y0=y[index];z0=z[index];yaw0=yaw
    }
    fun drag(p:Tip,index:Int){
        if(!p.finite)return
        val dx=p.x-strokeStart.x;val dy=p.y-strokeStart.y;val dz=p.z-strokeStart.z
        if(index==0){yaw=(yaw0+dx*135f)%360f;return}
        val a=yaw*PI.toFloat()/180
        val side=dx*cos(a)-dz*sin(a)
        val toward=dx*sin(a)+dz*cos(a)
        val arm=index==3||index==5
        val sign=if(index==3||index==7)-1 else 1
        when(index){
            1,2->{
                if(index==2)y[index]=(y0+side*115).coerceIn(-75f,75f)
                else z[index]=(z0-side*90).coerceIn(-38f,38f)
                x[index]=(x0+toward*100-dy*50).coerceIn(-35f,if(index==1)55f else 35f)
            }
            4,6->{
                x[index]=(x0-(toward+dy)*154).coerceIn(-140f,0f)
                z[index]=(z0+side*122).coerceIn(-90f,90f)
            }
            8,10->x[index]=(x0+(dy-toward)*135).coerceIn(0f,135f)
            11,12->{
                x[index]=(x0-toward*185).coerceIn(-72f,72f)
                z[index]=(z0+(side+dy)*145).coerceIn(-57f,57f)
            }
            13,14->{
                x[index]=(x0-(dy+toward)*127).coerceIn(-30f,52f)
                y[index]=(y0+side*107).coerceIn(-42f,42f)
            }
            else->{
                val spread=(sign*z0+(sign*side+dy)*109).coerceIn(if(arm)-4f else -8f,if(arm)166f else 70f)
                z[index]=sign*spread
                x[index]=(x0-toward*148).coerceIn(if(arm)-154f else -105f,if(arm)65f else 70f)
            }
        }
    }
    fun encode()=(listOf(yaw)+x.toList()+z.toList()+y.toList()).joinToString(",")
    fun restore(raw:String){
        val values=raw.split(',').map { it.toFloatOrNull()?.takeIf { f->f.isFinite() && abs(f)<=360f }?:return }
        // First edition stored only pitch and roll for the original 11 joints.
        val old=values.size==23
        if(!old && values.size!=1+3*joints.size)return
        val count=if(old)11 else joints.size
        yaw=values[0]
        x.fill(0f);z.fill(0f);y.fill(0f)
        repeat(count){
            x[it]=values[1+it]
            z[it]=values[1+it+count]
            if(!old)y[it]=values[1+it+2*count]
        }
    }
}
