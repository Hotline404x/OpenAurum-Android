package io.github.hotline404x.openaurum

import kotlin.math.*
import java.nio.*

internal const val STRIDE=10
// X and Z follow the plate in key units. Y is elevation. Slot zero is the enclosure.
internal class KeyMesh(val caps:List<Placement>, private val detail:Int) {
    val width=caps.maxOf { it.x+it.cap.width }
    val depth=caps.maxOf { it.y+it.cap.height }
    private var raw=FloatArray(65536)
    private var n=0
    private fun vertex(x:Float,y:Float,z:Float,nx:Float,ny:Float,nz:Float,
                       u:Float,v:Float,slot:Int,material:Int) {
        if(n+STRIDE>raw.size) raw=raw.copyOf(raw.size*2)
        raw[n++]=x;raw[n++]=y;raw[n++]=z
        raw[n++]=nx;raw[n++]=ny;raw[n++]=nz
        raw[n++]=u;raw[n++]=v;raw[n++]=slot.toFloat();raw[n++]=material.toFloat()
    }
    private data class Ring(val inset:Float,val y:Float,val up:Float)
    private fun body(cx:Float,cz:Float,w:Float,d:Float,r:Float,slot:Int,mat:Int,
                     layers:List<Ring>,steps:Int=1, tilt:Float=0f, seam:Int=0) {
        val count=4*(steps+1)
        fun emit(i:Int,l:Ring,top:Boolean=false,bottom:Boolean=false) {
            val side=(i%count)/(steps+1)
            val a=(side+(i%(steps+1)).toDouble()/steps)*PI/2
            val dx=cos(a).toFloat()
            val dz=sin(a).toFloat()
            val radius=min(r,min(w,d)*.45f-l.inset).coerceAtLeast(.005f)
            val x=(w/2-l.inset-radius)*(if(side==0||side==3) 1 else -1)+dx*radius
            val atJoin=seam!=0 && (side<2)==(seam>0)
            val z=if(atJoin) seam*.5001f else (d/2-l.inset-radius)*(if(side<2) 1 else -1)+dz*radius
            val slope=if(top) 1f else if(bottom) -1f else l.up
            val f=sqrt(1f-slope*slope)
            vertex(cx+x,l.y+tilt*z,cz+z,dx*f,slope,dz*f-tilt*slope,
                x/(w-2*l.inset)+.5f,if(atJoin) (seam+1)*.5f else z/(d-2*l.inset)+.5f,slot,if(top && mat==1) 2 else mat)
        }
        for(i in 0 until count) {
            for(j in 1 until layers.size) {
                val lo=layers[j-1]; val hi=layers[j]
                emit(i,lo);emit(i,hi);emit(i+1,hi)
                emit(i,lo);emit(i+1,hi);emit(i+1,lo)
            }
            if(i in 1 until count-1) {
                val hi=layers.last(); val lo=layers.first()
                emit(0,hi,true);emit(i+1,hi,true);emit(i,hi,true)
                emit(0,lo,false,true);emit(i,lo,false,true);emit(i+1,lo,false,true)
            }
        }
    }
    private fun box(x:Float,z:Float,w:Float,d:Float,base:Float,h:Float,slot:Int,mat:Int,r:Float=.03f) =
        body(x,z,w,d,r,slot,mat,listOf(Ring(0f,base,0f),Ring(0f,base+h,0f)))
    fun build():FloatBuffer {
        n=0
        caps.forEachIndexed { index,p ->
            val k=p.cap
            val x=p.x+k.width/2-width/2
            val z=p.y+k.height/2-depth/2
            val s=index+1
            val row=p.y-(depth-5).toInt()
            // The ISO return spans two plate positions. Join both halves at one height.
            val seam=if(k.scan==28 && k.width<2) (if(row==1) 1 else -1) else 0
            val h=if(seam!=0) .655f else .64f+abs(row-2)*.025f
            body(x,z,k.width-.055f,k.height-.055f,.066f,s,1,listOf(
                Ring(.016f,.298f,-.54f),Ring(0f,.33f,.09f),
                Ring(.078f,h-.055f,.27f),Ring(.105f,h-.012f,.79f),
                Ring(.142f,h,1f)),detail+1,if(seam!=0) 0f else (row-2)*.035f,seam)
            box(x,z,k.width-.012f,k.height-.012f,.049f,.035f,s,3)
            if(seam>=0) box(x,z,.69f,.69f,.086f,.125f,s,5)
            if(detail>0 && seam>=0) {
                box(x,z,.47f,.46f,.21f,.06f,s,7)
                box(x,z,.24f,.075f,.27f,.18f,s,8)
                box(x,z,.075f,.24f,.27f,.18f,s,8)
                if(k.width>=2f) for(dir in listOf(-1,1))
                    box(x+dir*(k.width/2-.38f),z,.26f,.35f,.09f,.28f,s,5)
            }
        }
        // Draw the plate and housing behind the caps for early depth rejection.
        body(0f,0f,width+.42f,depth+.42f,.24f,0,0,listOf(
            Ring(.10f,-.72f,-.8f),Ring(0f,-.62f,0f),Ring(0f,-.09f,0f),
            Ring(.055f,-.02f,.8f),Ring(.10f,0f,1f)),6)
        box(0f,0f,width+.09f,depth+.09f,0f,.048f,0,4,.12f)
        box(-width*.36f,-depth/2-.21f,.65f,.045f,-.46f,.24f,0,6)
        box(-width*.36f,-depth/2-.24f,.47f,.04f,-.38f,.06f,0,7)
        for(i in listOf(-1,1)) for(j in listOf(-1,1))
            box(i*(width/2-1f), j*(depth/2-.55f),1.32f,.46f,-.77f,.06f,0,6,.12f)
        return ByteBuffer.allocateDirect(n*4).order(ByteOrder.nativeOrder()).asFloatBuffer().also {
            it.put(raw,0,n); it.position(0)
            raw=FloatArray(65536) // only the GL buffer persists between frames
        }
    }
}
