package com.openroads.game
import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.FrameLayout
import android.opengl.GLSurfaceView
import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class MainActivity:Activity(){
 private lateinit var gl:GLSurfaceView; private lateinit var game:RoadRenderer
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
 @Suppress("DEPRECATION") window.decorView.systemUiVisibility=5894 or 1024 or 512 or 4096
 game=RoadRenderer();gl=GLSurfaceView(this).apply{setEGLContextClientVersion(2);setRenderer(game);renderMode=GLSurfaceView.RENDERMODE_CONTINUOUSLY}
 val root=FrameLayout(this);root.addView(gl);root.addView(Hud(this,game));setContentView(root)}
 override fun onPause(){gl.onPause();super.onPause()} override fun onResume(){super.onResume();gl.onResume()}
}
private class Hud(ctx:android.content.Context,val g:RoadRenderer):View(ctx){
 val p=Paint(3)
 override fun onDraw(c:Canvas){val w=width.toFloat();val h=height.toFloat()
 p.color=0xaa102131.toInt();c.drawRoundRect(20f,18f,210f,78f,16f,16f,p)
 p.color=Color.WHITE;p.textSize=21f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("OPEN ROADS",38f,46f,p)
 p.textSize=13f;p.typeface=Typeface.DEFAULT;c.drawText("FREE DRIVE  •  MOUNTAIN ROUTE",38f,66f,p)
 c.drawRoundRect(w-148,18f,w-18,78f,16f,16f,p);p.textSize=27f;p.typeface=Typeface.DEFAULT_BOLD
 c.drawText(String.format("%03d",g.speed.toInt()),w-132,55f,p);p.textSize=11f;c.drawText("KM/H",w-65,55f,p)
 p.color=0xaa102131.toInt();c.drawRoundRect(w/2-45,18f,w/2+45,82f,14f,14f,p)
 p.color=0xffd8e4d8.toInt();p.style=Paint.Style.STROKE;p.strokeWidth=4f
 val path=Path().apply{moveTo(w/2-20,72f);cubicTo(w/2+30,60f,w/2-24,39f,w/2+20,27f)};c.drawPath(path,p);p.style=Paint.Style.FILL
 p.color=0xffffc957.toInt();c.drawCircle(w/2,55f,5f,p)
 fun btn(x:Float,y:Float,t:String,active:Boolean=false){p.color=if(active)0xffe69a31.toInt() else 0xaa0c1b2b.toInt();c.drawCircle(x,y,36f,p);p.color=Color.WHITE;p.textSize=if(t.length>3)13f else 21f;p.typeface=Typeface.DEFAULT_BOLD;p.textAlign=Paint.Align.CENTER;c.drawText(t,x,y+6f,p);p.textAlign=Paint.Align.LEFT}
 val y=h-66f;btn(70f,y,"◀",g.left);btn(158f,y,"▶",g.right);btn(w-158f,y,"BRAKE",g.brake);btn(w-70f,y,"GAS",g.gas);btn(w-70f,h-150f,"CAM")
 }
 override fun onTouchEvent(e:MotionEvent):Boolean{val x=e.x;val y=e.y;val w=width.toFloat();val h=height.toFloat()
 fun near(a:Float,b:Float)=hypot(x-a,y-b)<53f
 if(e.actionMasked==MotionEvent.ACTION_DOWN||e.actionMasked==MotionEvent.ACTION_MOVE){g.left=near(70f,h-66f);g.right=near(158f,h-66f);g.brake=near(w-158f,h-66f);g.gas=near(w-70f,h-66f);if(e.actionMasked==MotionEvent.ACTION_DOWN&&near(w-70f,h-150f))g.cameraToggle=true;invalidate();return true}
 if(e.actionMasked==MotionEvent.ACTION_UP||e.actionMasked==MotionEvent.ACTION_CANCEL){g.left=false;g.right=false;g.brake=false;g.gas=false;invalidate();return true};return true}
}
private class RoadRenderer:GLSurfaceView.Renderer{
 @Volatile var left=false;@Volatile var right=false;@Volatile var gas=false;@Volatile var brake=false;@Volatile var cameraToggle=false;@Volatile var speed=0f
 var dist=0f;var steer=0f;var cam=0;var prog=0;var pos=0;var col=0;var mvpLoc=0
 val projection=FloatArray(16);val view=FloatArray(16);val vp=FloatArray(16);val mvp=FloatArray(16);val v=ArrayList<Float>(25000)
 override fun onSurfaceCreated(gl:GL10?,cfg:EGLConfig?){GLES20.glClearColor(.64f,.8f,.88f,1f);GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glEnable(GLES20.GL_CULL_FACE)
 val vs="attribute vec3 p;attribute vec4 c;uniform mat4 m;varying vec4 color;void main(){gl_Position=m*vec4(p,1.0);color=c;}"
 val fs="precision mediump float;varying vec4 color;void main(){gl_FragColor=color;}"
 fun sh(t:Int,s:String):Int{val id=GLES20.glCreateShader(t);GLES20.glShaderSource(id,s);GLES20.glCompileShader(id);return id}
 prog=GLES20.glCreateProgram();GLES20.glAttachShader(prog,sh(GLES20.GL_VERTEX_SHADER,vs));GLES20.glAttachShader(prog,sh(GLES20.GL_FRAGMENT_SHADER,fs));GLES20.glLinkProgram(prog)
 pos=GLES20.glGetAttribLocation(prog,"p");col=GLES20.glGetAttribLocation(prog,"c");mvpLoc=GLES20.glGetUniformLocation(prog,"m")
 }
 override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int){GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(projection,0,62f,w.toFloat()/h.coerceAtLeast(1),.1f,240f)}
 fun center(s:Float)=sin((dist+s)*.012f)*12f+sin((dist+s)*.031f)*3f
 fun vert(x:Float,y:Float,z:Float,color:Int){v.add(x);v.add(y);v.add(z);v.add(((color shr 16)and 255)/255f);v.add(((color shr 8)and 255)/255f);v.add((color and 255)/255f);v.add(1f)}
 fun tri(a:FloatArray,b:FloatArray,c:FloatArray,k:Int){vert(a[0],a[1],a[2],k);vert(b[0],b[1],b[2],k);vert(c[0],c[1],c[2],k)}
 fun quad(x:Float,y:Float,z:Float,X:Float,Y:Float,Z:Float,k:Int){tri(floatArrayOf(x,y,z),floatArrayOf(X,y,z),floatArrayOf(X,Y,Z),k);tri(floatArrayOf(x,y,z),floatArrayOf(X,Y,Z),floatArrayOf(x,Y,Z),k)}
 fun box(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,k:Int){
 val a=x-sx/2;val b=x+sx/2;val c=y-sy/2;val d=y+sy/2;val e=z-sz/2;val f=z+sz/2
 quad(a,c,e,b,d,e,k);quad(b,c,f,a,d,f,k);quad(a,c,f,a,d,e,k);quad(b,c,e,b,d,f,k);quad(a,d,e,b,d,f,k);quad(a,c,f,b,c,e,k)}
 fun tree(x:Float,z:Float,s:Float){box(x,.7f*s,z,.3f*s,1.4f*s,.3f*s,0xff72533b.toInt())
 for(j in 0..1){val y=1.3f*s+j*.7f*s;val rad=1f*s-j*.25f*s;for(i in 0..5){val a=i*PI/3;val b=(i+1)*PI/3;tri(floatArrayOf(x,y+1.5f*s,z),floatArrayOf(x+cos(a).toFloat()*rad,y,z+sin(a).toFloat()*rad),floatArrayOf(x+cos(b).toFloat()*rad,y,z+sin(b).toFloat()*rad),if(j==0)0xff315c45.toInt() else 0xff477552.toInt())}}}
 override fun onDrawFrame(gl:GL10?){val target=if(gas)112f else if(brake)0f else 36f;speed+=(target-speed)*.035f;dist+=speed/60f*.12f
 val t=(if(left)-1f else 0f)+(if(right)1f else 0f);steer=(steer+t*.035f).coerceIn(-1.7f,1.7f);if(!left&&!right)steer*=.985f
 if(cameraToggle){cam=(cam+1)%2;cameraToggle=false}
 GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
 Matrix.setLookAtM(view,0,steer*.25f,if(cam==0)5.2f else 9.5f,if(cam==0)9f else 15f,0f,1f,-9f,0f,1f,0f);Matrix.multiplyMM(vp,0,projection,0,view,0)
 v.clear()
 for(s in -24..150 step 6){val z=-s.toFloat();val h=.12f+sin((dist+s)*.02f).toFloat()*.45f;val h2=.12f+sin((dist+s+6f)*.02f).toFloat()*.45f;val c=center(s.toFloat());val n=center(s+6f)
 quad(-55f,h,z,55f,h2,z-6f,0xff69845e.toInt());quad(c-3.6f,.13f,z,n+3.6f,.13f,z-6f,0xff343a3d.toInt())
 quad(c-3.8f,.14f,z,n-3.55f,.14f,z-6f,0xffe7e0c9.toInt());quad(c+3.55f,.14f,z,n+3.8f,.14f,z-6f,0xffe7e0c9.toInt())
 if(s%12==0)quad(c-.09f,.15f,z,n+.09f,.15f,z-5f,0xffffd36a.toInt())}
 for(s in -12..145 step 13){val c=center(s.toFloat());tree(c-8.5f,-s.toFloat(),.85f);tree(c+9f,-s.toFloat()-3f,.9f)
 if(s%26==0){box(c-5.2f,2f,-s.toFloat(),.12f,4f,.12f,0xff555b5d.toInt());box(c-4.8f,4f,-s.toFloat(),.8f,.12f,.3f,0xffffe9ae.toInt())}}
 // red player car and windows
 box(steer,.72f,.2f,2.05f,.62f,3.5f,0xffc52d27.toInt());box(steer,1.22f,-.22f,1.5f,.55f,1.7f,0xffdb4538.toInt());box(steer,1.27f,-.24f,1.23f,.4f,1.35f,0xff8bbbc8.toInt())
 for(x in listOf(steer-.78f,steer+.78f)){box(x,.42f,-1.2f,.32f,.34f,.3f,0xff17191b.toInt());box(x,.42f,1.25f,.32f,.34f,.3f,0xff17191b.toInt())}
 for(x in listOf(steer-.67f,steer+.67f))box(x,.8f,-1.58f,.28f,.13f,.08f,0xffffefc2.toInt())
 val a=FloatArray(v.size);for(i in v.indices)a[i]=v[i];val buf=ByteBuffer.allocateDirect(a.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();buf.put(a).position(0)
 GLES20.glUseProgram(prog);GLES20.glEnableVertexAttribArray(pos);GLES20.glEnableVertexAttribArray(col);buf.position(0);GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,28,buf);buf.position(3);GLES20.glVertexAttribPointer(col,4,GLES20.GL_FLOAT,false,28,buf)
 Matrix.setIdentityM(mvp,0);Matrix.multiplyMM(mvp,0,vp,0,mvp,0);GLES20.glUniformMatrix4fv(mvpLoc,1,false,mvp,0);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,a.size/7)
 GLES20.glDisableVertexAttribArray(pos);GLES20.glDisableVertexAttribArray(col)
 }
}
