package dev.goldpulse

import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.Vector3
import dev.goldpulse.TouchPart.*
import kotlin.math.abs
import kotlin.math.max

// These are contact surfaces, not the larger bounds used to fit a model and
// its entire animation envelope in the window. Children inherit the rig's
// current transform, so moving planets, paws and branches remain touchable.
internal class MiniSurfaces(
    private val content:SpatialViewContent,
    private val root:Entity,
    id:Int, private val variant:Int
) {
    // The rigid GLB root is only translated and uniformly scaled. The
    // window's own placement can change without changing these two values.
    private val model=checkNotNull(root.components[TransformComponent::class.java])
    private val origin=model.position
    private val scale=model.scaleVector.x
    private val hits=mutableMapOf<Long,TouchZone>()
    val count get()=hits.size

    private fun sphere(r:Float,x:Float=0f,y:Float=0f,z:Float=0f):ShapeResource {
        val ball=ShapeResource.createSphere(r)
        return if(x==0f && y==0f && z==0f)ball else ball.offsetByTranslation(Vector3(x,y,z))
    }
    private fun box(w:Float,h:Float,d:Float,x:Float=0f,y:Float=0f,z:Float=0f)=
        ShapeResource.createBox(Vector3(w,h,d)).offsetByTranslation(Vector3(x,y,z))

    private fun bind(name:String,part:TouchPart,index:Int,vararg shapes:ShapeResource){
        val node=if(name.isEmpty())root else checkNotNull(root.findEntity(name)){"Missing contact joint $name"}
        node.components.set(CollisionComponent(shapes.toList(),PhysicsMaterialResource(.5f,.4f,.1f)))
        node.components.set(InteractableComponent())
        hits[node.id]=TouchZone(part,index)
    }

    init {
        when(id){
            111->bind("",Coals,0,
                box(2.28f,.48f,2.28f,y=.22f),sphere(.98f,y=.78f),
                sphere(.716f,y=1.47f),sphere(.39f,y=2.058f))
            112->bind("",Glass,0,box(9.09f,4.42f,4.09f,y=-.058f))
            113->{
                bind("",Pond,0,box(2.55f,.51f,2.49f,y=.253f),
                    sphere(.452f,-.232f,.891f,-.144f),sphere(.335f,-.16f,1.439f,-.202f))
                val widths=floatArrayOf(.668f,.791f,.797f,.785f,.546f,.471f,.583f,.692f)
                for(i in widths.indices){
                    val r=widths[i]*(if(variant==3).81f else 1f)
                    bind("Crown$i",Leaves,i,box(1.81f*r,.475f,1.69f*r,y=.073f))
                }
                if(variant==0)bind("Butterfly",Leaves,8,sphere(.19f))
                if(variant==3)bind("WinterBody",Leaves,8,sphere(.296f,y=.19f))
            }
            114->{
                bind("",Earth,0,sphere(1.263f))
                bind("MoonBall",Moon,0,sphere(.249f))
            }
            115->{
                bind("",Bottle,0,box(1.694f,.39f,1.694f,y=.199f),
                    sphere(1.245f,y=1.29f),sphere(1.083f,y=1.78f),sphere(.483f,y=2.882f))
                bind("WeatherVane",Vane,0,box(.849f,.578f,.32f,y=.16f),sphere(.37f,y=-.105f))
            }
            116->{
                // The two LODs never coexist. Give the tiny orbiting planets
                // a fingertip allowance, but keep the close-ups true to scale.
                val radius=floatArrayOf(.096f,.138f,.148f,.114f,.337f,.291f,.207f,.198f)
                bind("Sol",Planet,0,sphere(.534f))
                for(i in radius.indices){
                    bind("Disc$i",Planet,i+1,sphere(max(.318f,radius[i]+.105f)))
                    bind("Detail$i",Planet,i+1,sphere(1.014f*radius[i]))
                }
            }
            117->{
                bind("Body",Pet,0,sphere(.81f,y=.01f),sphere(.461f,y=-.107f,z=.414f))
                for(i in intArrayOf(-1,1)){
                    val side=if(i<0)"L" else "R"
                    bind("Arm$side",Paw,i,sphere(.225f,.088f*i,-.162f,.156f))
                    if(variant!=0)bind("Ear$side",Pet,i,box(.349f,if(variant==1).919f else .471f,
                        .304f,y=if(variant==1).38f else .188f))
                }
                if(variant==0)bind("Tuft",Pet,0,sphere(.305f,y=.265f))
            }
            118->{
                bind("",Island,0,box(2.61f,.661f,2.485f,y=-.047f),
                    sphere(.859f,y=-.576f),sphere(.578f,.809f,.686f,-.058f),
                    box(.593f,1.31f,.463f,.115f,-.38f,1.432f))
                bind("Gearbox",Sails,0,box(1.498f,1.508f,.184f,0f,1.113f,.624f))
                bind("TreeTop",Island,0,sphere(.561f))
                bind("TreeNight",Island,0,sphere(.561f))
            }
        }
    }

    fun zone(node:Entity?,p:Tip):TouchZone? {
        val hit=hits[node?.id]?:return null
        return when(hit.part){
            TouchPart.Island->if(p.z>.991f && p.y<.416f && abs(p.x-.115f)<.558f)TouchZone(TouchPart.Falls) else hit
            TouchPart.Bottle->when{
                p.y>=2.89f->TouchZone(TouchPart.Vane)
                p.y<1.461f->TouchZone(TouchPart.Water)
                else->hit
            }
            TouchPart.Pet->if(p.y<1.048f && hit.index==0)TouchZone(TouchPart.Belly) else hit
            TouchPart.Pond->if(p.y>.81f)TouchZone(TouchPart.Leaves,-1) else hit
            else->hit
        }
    }
    fun local(position:Vector3):Tip {
        // Explicitly undo the root transform. On PICO 6.3.4 the inverse
        // convertPosition overload returns view-local metres even when an
        // Entity was passed as the destination. Tested by native round trips.
        val p=content.convertPosition(position,ViewCoordinateSpace.Local,content.localSpatialCoordinateSpace)
        return Tip((p.x-origin.x)/scale,(p.y-origin.y)/scale,(p.z-origin.z)/scale)
    }
    fun view(p:Tip)=content.convertPosition(Vector3(p.x,p.y,p.z),root,ViewCoordinateSpace.Local)
}
