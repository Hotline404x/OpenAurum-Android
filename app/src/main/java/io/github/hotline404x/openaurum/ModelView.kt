package io.github.hotline404x.openaurum

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.compose.ui.graphics.Color
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

internal data class Graphics(val quality:Int=0,val shadows:Boolean=true,val reflections:Boolean=true,
                             val aa:Boolean=true,val fps:Int=60,val adaptive:Boolean=false)
internal data class Camera(val yaw:Float=-10f,val pitch:Float=54f,val zoom:Float=1f,val x:Float=0f,val y:Float=0f)
internal data class Scene(val light:Lighting,val pressed:Set<Int>,val auto:Boolean,val motion:Boolean,
                          val paused:Float?,val reset:Int,val trigger:Int)

internal fun stepTravel(old:Float,pressed:Boolean,dt:Float):Float {
    val target=if(pressed) 1f else 0f
    return old+(target-old)*(1f-exp(-dt*(if(pressed) 45f else 23f)))
}

// Atlas cells are twice as wide as tall. Compensate for the physical cap aspect ratio.
internal fun legendScale(k:Cap) = 2f*(k.height-.34f)/(k.width-.34f)

internal fun bufferWidth(g:Graphics, width:Int, slow:Boolean):Int=when {
    g.adaptive && slow -> min(width,1080)
    g.quality==1 -> min(width,1280)
    g.adaptive -> min(width,1680)
    else -> width
}

internal class ModelView(context:Context, private val keys:List<Placement>, private val settings:Graphics,
                         initial:Scene, val failure:()->Unit):GLSurfaceView(context) {
    private var slow=false
    private fun resizeBuffer(w:Int,h:Int) {
        if(w<=0 || h<=0) return
        val target=bufferWidth(settings,w,slow)
        if(target<w) holder.setFixedSize(target,(target.toFloat()*h/w).roundToInt().coerceAtLeast(1))
        else holder.setSizeFromLayout()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        resizeBuffer(w,h)
    }
    private val engine=ModelRenderer(keys,settings,initial, {
        post {
            if(!slow && isAttachedToWindow) {
                slow=true
                resizeBuffer(width,height)
                wake()
            }
        }
    }) { post { failure() } }
    private var px=0f
    private var py=0f
    private var active=false
    private var queued=false
    private var settling=0L
    private var nextDraw=0L
    private var pointers=0
    private val tick=object:Runnable {
        override fun run() {
            queued=false
            if(!active || !isShown || windowVisibility!=View.VISIBLE) return
            val now=System.nanoTime()
            if(now+1_000_000L>=nextDraw) {
                val interval=1_000_000_000L/settings.fps
                nextDraw=(if(now-nextDraw>=interval) now else nextDraw)+interval
                requestRender()
            }
            val scene=engine.scene
            if(scene.auto || now<settling || (scene.motion && scene.light.mode in 2..15 && scene.paused==null)) schedule()
        }
    }
    private fun schedule() {
        if(!queued && active) { queued=true;postOnAnimation(tick) }
    }
    private fun wake() { settling=System.nanoTime()+340_000_000; schedule() }
    fun update(value:Scene) {
        if(value.reset!=engine.scene.reset) engine.camera=Camera()
        if(value!=engine.scene) { engine.scene=value;wake() }
    }
    fun running(value:Boolean) {
        if(active==value) return
        active=value
        if(value) {onResume(); wake()} else {removeCallbacks(tick);queued=false;onPause()}
    }
    override fun onWindowVisibilityChanged(visibility:Int) {
        super.onWindowVisibilityChanged(visibility)
        if(visibility==View.VISIBLE && active) wake()
    }
    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser { egl,display ->
            val count=IntArray(1)
            fun config(msaa:Int,depth:Int):EGLConfig? {
                val attr=intArrayOf(EGL10.EGL_RENDERABLE_TYPE,64,EGL10.EGL_RED_SIZE,8,
                    EGL10.EGL_GREEN_SIZE,8,EGL10.EGL_BLUE_SIZE,8,EGL10.EGL_DEPTH_SIZE,depth,
                    EGL10.EGL_SAMPLE_BUFFERS,if(msaa>0) 1 else 0,EGL10.EGL_SAMPLES,msaa,EGL10.EGL_NONE)
                val out=arrayOfNulls<EGLConfig>(1)
                return if(egl.eglChooseConfig(display,attr,out,1,count) && count[0]>0) out[0] else null
            }
            val aa=if(settings.aa) (if(settings.quality>=3) 4 else 2) else 0
            config(aa,24) ?: config(aa,16) ?: config(0,16)
        }
        setRenderer(engine)
        renderMode=RENDERMODE_WHEN_DIRTY
    }
    private val pinch=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(detector:ScaleGestureDetector):Boolean {
            zoom(detector.scaleFactor);return true
        }
    })
    private fun zoom(step:Float) {
        val c=engine.camera
        engine.camera=c.copy(zoom=(c.zoom*step).coerceIn(.55f,3.2f));wake()
    }
    override fun onGenericMotionEvent(event:MotionEvent):Boolean {
        if(event.actionMasked==MotionEvent.ACTION_SCROLL) {
            zoom(1.12f.pow(event.getAxisValue(MotionEvent.AXIS_VSCROLL)));return true
        }
        return super.onGenericMotionEvent(event)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(e)
        val two=e.pointerCount>=2
        val x=if(two) (e.x+e.getX(1))/2 else e.x
        val y=if(two) (e.y+e.getY(1))/2 else e.y
        if(e.actionMasked==MotionEvent.ACTION_MOVE && pointers==e.pointerCount) {
            val c=engine.camera
            val dx=(x-px)/width.coerceAtLeast(1)
            val dy=(y-py)/height.coerceAtLeast(1)
            engine.camera=if(two || e.metaState and android.view.KeyEvent.META_SHIFT_ON!=0 || e.buttonState and MotionEvent.BUTTON_TERTIARY!=0)
                c.copy(x=(c.x+dx*2).coerceIn(-1.4f,1.4f),y=(c.y-dy*2).coerceIn(-1.4f,1.4f))
            else c.copy(yaw=(c.yaw+dx*260)%360,pitch=(c.pitch+dy*150)%360)
            wake()
        }
        px=x;py=y;pointers=e.pointerCount
        return true
    }
}

private class ModelRenderer(val keys:List<Placement>,val graphics:Graphics,initial:Scene,val reduce:()->Unit,
                            val failed:()->Unit):GLSurfaceView.Renderer {
    @Volatile var scene=initial
    @Volatile var camera=Camera()
    private var program=0
    private var count=0
    private var aspect=1f
    private val detail=(graphics.quality-1).coerceIn(0,3)
    private val mesh=KeyMesh(keys,detail)
    private var amount=0f
    private val view=FloatArray(16)
    private val projection=FloatArray(16)
    private val matrix=FloatArray(16)
    private val state=FloatArray(112*4)
    private var tick=0L
    private var angle=0f
    private var reset=-1
    private var phase=0f
    private var cameraLoc=0
    private var orbitLoc=0
    private var optionsLoc=0
    private var stateLoc=0
    private val cells=keys.map { p->boardCells.firstOrNull { it.key.index==p.led } }
    private var previous:Lighting?=null
    private val staticColor=Array(keys.size){ Color.Black }
    private fun shader(kind:Int,code:String):Int {
        val id=glCreateShader(kind)
        glShaderSource(id,code);glCompileShader(id)
        val check=IntArray(1)
        glGetShaderiv(id,GL_COMPILE_STATUS,check,0)
        check(check[0]!=0){glGetShaderInfoLog(id)}
        return id
    }
    override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?) {
        try {
            program=glCreateProgram()
            for(id in listOf(shader(GL_VERTEX_SHADER,modelVertex),shader(GL_FRAGMENT_SHADER,modelFragment))) {
                glAttachShader(program,id);glDeleteShader(id)
            }
            glLinkProgram(program)
            val ids=IntArray(1)
            glGetProgramiv(program,GL_LINK_STATUS,ids,0)
            check(ids[0]!=0){glGetProgramInfoLog(program)}
            glUseProgram(program)
            val data=mesh.build()
            count=data.remaining()/STRIDE
            glGenBuffers(1,ids,0);glBindBuffer(GL_ARRAY_BUFFER,ids[0])
            glBufferData(GL_ARRAY_BUFFER,data.remaining()*4,data,GL_STATIC_DRAW)
            var offset=0
            for((i,size) in listOf(3,3,2,2).withIndex()) {
                glVertexAttribPointer(i,size,GL_FLOAT,false,STRIDE*4,offset)
                glEnableVertexAttribArray(i);offset+=size*4
            }
            val material=FloatArray(112)
            keys.forEachIndexed { i,p ->
                material[i+1]=when {
                    p.cap.scan==57 || p.cap.scan==1 -> 2f
                    p.cap.width>1 || p.cap.scan in listOf(103,105,106,108) -> 1f
                    else -> 0f
                }
            }
            glUniform1fv(glGetUniformLocation(program,"capFinish[0]"),112,material,0)
            glGenTextures(1,ids,0);glBindTexture(GL_TEXTURE_2D,ids[0])
            val tile=if(detail==0)64 else 128
            val bitmap=Bitmap.createBitmap(tile*8,tile*8,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(bitmap)
            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color=android.graphics.Color.WHITE;typeface=Typeface.DEFAULT_BOLD;textAlign=Paint.Align.CENTER
            }
            keys.forEachIndexed { i,p->
                val k=p.cap
                if(k.scan==28 && k.width==1.25f) return@forEachIndexed
                val cx=((i+1)%8+.5f)*tile
                val cy=((i+1)/8+.5f)*tile*.5f
                pen.textSize=tile*(if(k.height>1) .13f else .22f)
                val sx=legendScale(k)
                canvas.save()
                canvas.scale(min(sx,tile*.89f/pen.measureText(k.label).coerceAtLeast(1f)),1f,cx,cy)
                canvas.drawText(k.label,cx,cy-(pen.ascent()+pen.descent())/2,pen)
                canvas.restore()
            }
            GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0);bitmap.recycle()
            glGenerateMipmap(GL_TEXTURE_2D)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR)
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)
            glClearColor(.045f,.058f,.09f,1f)
            stateLoc=glGetUniformLocation(program,"state[0]")
            optionsLoc=glGetUniformLocation(program,"options")
            orbitLoc=glGetUniformLocation(program,"orbit")
            cameraLoc=glGetUniformLocation(program,"camera")
            check(glGetError()==GL_NO_ERROR)
            android.util.Log.i("Aurum3D","Mesh ready triangles=${count/3}")
        } catch(e:Exception) {
            program=0
            android.util.Log.e("Aurum3D","Renderer",e)
            failed()
        }
    }
    override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int) {
        glViewport(0,0,w,h)
        aspect=w.coerceAtLeast(1).toFloat()/h.coerceAtLeast(1)
        android.util.Log.i("Aurum3D","Viewport ${w}x$h")
    }
    private var samples=0
    private var start=0L
    override fun onDrawFrame(gl:GL10?) {
        if(program==0)return
        val now=System.nanoTime()
        if(now-tick>400_000_000 && samples<31) samples=0
        val dt=if(now-tick>350_000_000L) 1f/60 else ((now-tick)/1e9f).coerceIn(.001f,.08f)
        tick=now
        val s=scene
        val c=camera
        if(reset!=s.reset){ angle=0f;reset=s.reset }
        if(s.auto) angle=(angle+dt*20)%360
        val light=s.light
        if(s.motion) phase=(phase+dt/(5.4f-1.6f*light.speed))%1f
        val changed=previous!=light
        if(changed) {
            previous=light
            for(i in keys.indices) staticColor[i]=when(light.mode) {
                0->Color.Black
                16->rgb(light.rgb(keys[i].led.takeIf { it>=0 } ?: keysFallback(i)))
                else->rgb(light.color)
            }
            amount=when {
                light.mode==16->1f
                light.previewOnly->Lighting(mode=16,level=light.level).factor.toFloat()
                light.multi->light.level/10f
                else->light.factor.toFloat()
            }
        }
        for(i in keys.indices) {
            val k=keys[i]
            val slot=(i+1)*4
            val down=k.cap.scan in s.pressed
            val travel=if(s.motion) stepTravel(state[slot+3],down,dt) else if(down)1f else 0f
            state[slot+3]=travel
            val cell=cells[i] ?: boardCells[i%boardCells.size]
            val color=when {
                light.mode==0 || light.level==0 -> Color.Black
                light.mode==16 -> staticColor[i]
                else -> effectColors(light,cell,s.paused ?: phase,s.trigger,staticColor[i],amount).rim
            }
            state[slot]=color.red+(1-color.red)*travel
            state[slot+1]=color.green+(1-color.green)*travel
            state[slot+2]=color.blue+(1-color.blue)*travel
        }
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        // Fit the rotated enclosure before applying user zoom and pan.
        val yaw=(c.yaw+angle)*PI.toFloat()/180f
        val pitch=c.pitch*PI.toFloat()/180f
        val w=mesh.width+.42f
        val d=mesh.depth+.5f
        val cy=cos(yaw)
        val sy=sin(yaw)
        val cp=cos(pitch)
        val sp=sin(pitch)
        var distance=0f
        for(corner in 0..7) {
            val x=if(corner and 1==0) w*.5f else -w*.5f
            val y=if(corner and 2==0) .8f else -.8f
            val z=if(corner and 4==0) d*.5f else -d*.5f
            val rotatedZ=z*cy-x*sy
            val extent=max(abs(x*cy+z*sy)/aspect,abs(y*cp-rotatedZ*sp))
            distance=max(distance,rotatedZ*cp+y*sp+extent*2.98f)
        }
        Matrix.perspectiveM(projection,0,40f,aspect,.4f,180f)
        projection[0]*=c.zoom;projection[5]*=c.zoom
        projection[8]=-c.x;projection[9]=-c.y
        Matrix.setIdentityM(view,0)
        Matrix.translateM(view,0,0f,0f,-distance)
        Matrix.rotateM(view,0,c.pitch,1f,0f,0f)
        Matrix.rotateM(view,0,c.yaw+angle,0f,1f,0f)
        Matrix.multiplyMM(matrix,0,projection,0,view,0)
        view[14]=0f
        glUniformMatrix4fv(cameraLoc,1,false,matrix,0)
        glUniformMatrix4fv(orbitLoc,1,false,view,0)
        glUniform3f(optionsLoc,if(graphics.shadows)1f else 0f,if(graphics.reflections)1f else 0f,distance)
        glUniform4fv(stateLoc,keys.size+1,state,0)
        glDrawArrays(GL_TRIANGLES,0,count)
        if(samples++==0)start=now
        if(graphics.adaptive && samples==11 && now-start>550_000_000L) reduce()
        if(samples==31) {
            android.util.Log.i("Aurum3D","30 intervals ms=${(now-start)/1000000} GL=${glGetError()}")
        }
    }
    private fun keysFallback(i:Int)=boardCells[i%boardCells.size].key.index
}
