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
import kotlin.math.sqrt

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
    private val fruit=ArrayList<Entity>()
    fun branchPoint(index:Int):Tip {
        val center=fruit[index].convertPositionTo(Vector3.ZERO,root)
        return Tip(center.x,center.y,center.z)
    }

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
        if(part==Citrus)fruit.add(node)
    }

    init {
        when(id){
            111->{
                bind("",Coals,0,box(2.28f,.48f,2.28f,y=.22f),sphere(.98f,y=.78f),
                    sphere(.716f,y=1.47f),sphere(.39f,y=2.058f))
                bind("Skewer",Skewer,0,box(.953f,.478f,.469f),
                    box(.966f,.25f,.272f,x=1.115f),box(.317f,.154f,.154f,x=.545f))
            }
            112->bind("",Glass,0,box(9.09f,4.42f,4.09f,y=-.058f))
            113->{
                bind("",Pond,0,box(2.55f,.51f,2.49f,y=.253f),
                    sphere(.452f,-.232f,.891f,-.144f),sphere(.335f,-.16f,1.439f,-.202f))
                val widths=floatArrayOf(.668f,.791f,.797f,.785f,.546f,.471f,.583f,.692f)
                for(i in widths.indices){
                    val r=widths[i]*(if(variant==3).81f else 1f)
                    val pad=if(variant==0)box(1.79f*r,.364f,1.66f*r,y=.139f)
                        else box(1.81f*r,.475f,1.69f*r,y=.073f)
                    bind("Crown$i",Leaves,i,pad)
                }
                if(variant==0){
                    bind("Butterfly",Leaves,8,sphere(.19f))
                    bind("Basket",Basket,0,box(.455f,.291f,.459f,y=.132f),
                        box(.374f,.185f,.16f,y=.349f,z=-.203f))
                    repeat(CitrusHarvest.FRUIT){bind("Citrus$it",Citrus,it,sphere(.132f))}
                }
                if(variant==3)bind("WinterBody",Leaves,8,sphere(.296f,y=.19f))
            }
            114->{
                bind("",Earth,0,sphere(1.263f))
                bind("MoonBall",Moon,0,sphere(.249f))
                bind("Airframe",Aircraft,0,box(.386f,.154f,.162f),box(.16f,.132f,.482f,.045f,.023f))
            }
            115->{
                bind("",Bottle,0,box(1.694f,.39f,1.694f,y=.199f),
                    box(2.376f,1.939f,.861f,y=1.412f),box(.861f,1.939f,2.376f,y=1.412f),
                    box(1.753f,1.945f,1.753f,y=1.413f),
                    sphere(1.252f,y=1.31f),sphere(1.137f,y=1.749f),sphere(.483f,y=2.882f))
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
                    if(variant==3)bind("Arm$side",Paw,i,sphere(.221f,.119f*i,-.187f,.121f),
                        sphere(.183f,.246f*i,-.321f,.164f))
                    else bind("Arm$side",Paw,i,sphere(.189f,.103f*i,-.109f,.105f),
                        sphere(.203f,.179f*i,-.239f,.24f))
                    if(variant!=0)bind("Ear$side",Pet,i,box(.349f,if(variant==1).919f else .471f,
                        .304f,y=if(variant==1).38f else .188f))
                }
                // Small joints get their own local volumes. A ball around
                // the whole tail would also catch strokes aimed at the back.
                when(variant){
                    0->bind("Tuft",Pet,0,sphere(.195f,y=.247f),
                        sphere(.192f,-.271f,.346f,.048f),sphere(.192f,.301f,.424f,.046f))
                    1->bind("Tail",Tail,0,sphere(.26f,-.305f,-.096f,-.291f))
                    2->bind("Tail",Tail,0,sphere(.163f,.273f,-.066f,-.129f),
                        sphere(.173f,.528f,-.039f,-.217f),sphere(.183f,.766f,.072f,-.231f),
                        sphere(.188f,.924f,.296f,-.214f),sphere(.177f,.903f,.534f,-.153f),
                        sphere(.146f,.771f,.663f,-.101f))
                    3->bind("Tail",Tail,0,box(.612f,.237f,.464f,-.294f,-.349f,-.355f))
                    4->{
                        bind("Tail",Tail,0,sphere(.184f,.308f,-.156f,-.261f),
                            sphere(.157f,.551f,-.179f,-.344f),sphere(.14f,.765f,-.137f,-.365f),
                            sphere(.122f,.956f,-.021f,-.372f),sphere(.149f,1.071f,.207f,-.348f))
                        for(i in intArrayOf(-1,1))bind(if(i<0)"WingL" else "WingR",Wing,i,
                            box(.324f,.396f,.149f,.406f*i,.009f,-.078f),
                            box(.184f,.362f,.138f,.509f*i,.282f,-.054f),
                            box(.224f,.217f,.137f,.309f*i,-.172f,-.069f))
                    }
                }
            }
            124->{
                bind("",Clockwork,0,box(3.09f,.69f,2.02f,y=.397f),
                    box(2.99f,.78f,.29f,y=1.12f,z=-1.008f),
                    box(2.96f,.833f,.29f,y=1.925f,z=-1.164f),
                    sphere(.566f,-.72f,1.19f,.045f),sphere(.317f,-.72f,1.724f,.045f),
                    box(1.27f,.561f,.629f,.65f,1.077f,.042f))
                bind("Winder",Clockwork,1,sphere(.267f,.433f))
            }
            125->{
                PoseRig.joints.forEachIndexed { i,name->
                    val shape=when(i){
                        0->box(1.24f,.16f,1.24f,y=.075f)
                        1->box(.42f,.644f,.36f,y=.296f)
                        2->sphere(.199f,y=.209f)
                        3,5->box(.215f,.47f,.215f,y=-.19f)
                        4,6->box(.182f,.397f,.18f,y=-.164f)
                        7,9->box(.25f,.63f,.26f,y=-.294f)
                        8,10->box(.217f,.567f,.21f,y=-.24f)
                        11,12->box(.159f,.29f,.193f,y=-.103f)
                        else->box(.208f,.19f,.424f,y=-.048f,z=.102f)
                    }
                    bind(name,Joint,i,shape)
                }
            }
            118->{
                bind("Puffin",Puffin,0,sphere(.156f,y=.193f,z=.016f),
                    sphere(.134f,y=.28f,z=.076f),box(.279f,.121f,.262f,y=.061f,z=.009f))
                bind("",Island,0,box(2.61f,.661f,2.485f,y=-.047f),
                    sphere(.859f,y=-.576f),sphere(.578f,.809f,.686f,-.058f))
                for(lighting in listOf("Sunlit","Moonlit"))
                    bind(lighting,Falls,0,box(.535f,.75f,.293f,.097f,-.094f,1.39f),
                        box(.526f,.71f,.267f,.116f,-.754f,1.562f))
                // Attach the four vanes to the rotating day/night joints.
                // Space between canvas panels stays open to the fingers.
                for(blades in listOf("Mill","NightMill"))
                    bind(blades,Sails,0,sphere(.187f,z=.029f),
                        box(.308f,.786f,.164f,.054f,.501f,.029f),
                        box(.308f,.786f,.164f,-.054f,-.501f,.029f),
                        box(.786f,.308f,.164f,-.501f,.054f,.029f),
                        box(.786f,.308f,.164f,.501f,-.054f,.029f))
                bind("TreeTop",Island,0,sphere(.561f))
                bind("TreeNight",Island,0,sphere(.561f))
            }
        }
    }

    fun zone(node:Entity?,p:Tip):TouchZone? {
        val hit=hits[node?.id]?:return null
        return when(hit.part){
            TouchPart.Bottle->when{
                p.y>=2.89f->TouchZone(TouchPart.Vane)
                p.y<1.391f->TouchZone(TouchPart.Water)
                p.y<1.919f->TouchZone(TouchPart.Beacon)
                else->hit
            }
            TouchPart.Pet->if(p.y<1.048f && hit.index==0)TouchZone(TouchPart.Belly) else hit
            TouchPart.Pond->if(p.y>.81f)TouchZone(TouchPart.Leaves,-1) else hit
            else->hit
        }
    }
    fun normal(node:Entity?,zone:TouchZone,p:Tip):Tip? {
        return when(zone.part){
            Glass->{
                val sx=4.545f-abs(p.x)
                val sy=2.21f-abs(p.y+.058f)
                val sz=2.045f-abs(p.z)
                when{
                    sy<minOf(sx,sz)->Tip(0f,1f,0f)
                    sx<sz->Tip(1f,0f,0f)
                    else->Tip(0f,0f,1f)
                }
            }
            Pond->Tip(0f,1f,0f)
            Belly,Sails,Skewer,Puffin,Aircraft->Tip(0f,0f,1f)
            Water,Beacon,Bottle->{
                val r=sqrt(p.x*p.x+p.z*p.z)
                if(r>.1f)Tip(p.x/r,0f,p.z/r) else null
            }
            Earth,Moon,Planet,Citrus->{
                val center=if(node==null || node===root)Vector3.ZERO else node.convertPositionTo(Vector3.ZERO,root)
                val x=p.x-center.x;val y=p.y-center.y;val z=p.z-center.z
                val r=sqrt(x*x+y*y+z*z)
                if(r>.0001f)Tip(x/r,y/r,z/r) else null
            }
            else->null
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
