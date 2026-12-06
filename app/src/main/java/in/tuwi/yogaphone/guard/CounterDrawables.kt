package `in`.tuwi.yogaphone.guard

import android.graphics.*
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import kotlin.math.*
import kotlin.random.Random

/** The approved Shorts counter art, drawn in the preview's 96 x 96 coordinate space. */
class CounterIconDrawable(val style: GuardStyle) : Drawable(), Animatable {
    var count: Int = 0
        set(value) { field = value.coerceAtLeast(0); speed = CounterLogic.speedFactor(field); invalidateSelf() }
    var speed: Float = 1f
        set(value) { field = value.coerceAtLeast(.35f); invalidateSelf() }
    var flare: Float = 0f
        set(value) { field = value.coerceIn(0f, 1f); invalidateSelf() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val random = Random(style.ordinal * 7919 + 7)
    private val particles = mutableListOf<Particle>()
    private val folds = makeFolds()
    private var running = false
    private var startedAt = 0L
    private var lastAt = 0L
    private var staticTime = .65f
    private var alphaValue = 255
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            invalidateSelf()
            scheduleSelf(this, SystemClock.uptimeMillis() + 33L)
        }
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val now = SystemClock.uptimeMillis()
        val dt = if (running && lastAt > 0) ((now - lastAt) / 1000f).coerceIn(0f, .05f) / speed else 0f
        val t = if (running) (now - startedAt) / 1000f / speed else staticTime
        lastAt = now
        val s = min(bounds.width(), bounds.height()) / 96f
        canvas.save()
        canvas.translate(bounds.exactCenterX(), bounds.exactCenterY())
        val flareScale = 1f + .4f * sin(PI * flare).toFloat()
        canvas.scale(s * flareScale, s * flareScale)
        canvas.translate(-48f, -48f)
        paint.alpha = alphaValue
        when (style) {
            GuardStyle.FIRE_HEAD -> drawFire(canvas, t, dt)
            GuardStyle.MONEY_BURNING -> drawMoney(canvas, t, dt)
            GuardStyle.HEARTBEAT -> drawHeart(canvas, t)
            GuardStyle.BRAIN_MELT -> drawBrain(canvas, t, dt)
            GuardStyle.SIMPLE -> drawSimple(canvas)
        }
        canvas.restore()
    }

    private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray, stops: FloatArray? = null) =
        LinearGradient(x0, y0, x1, y1, colors, stops, Shader.TileMode.CLAMP)

    private fun radial(x: Float, y: Float, radius: Float, inner: Int, outer: Int) =
        RadialGradient(x, y, radius, inner, outer, Shader.TileMode.CLAMP)

    private fun drawFire(c: Canvas, t: Float, dt: Float) {
        paint.shader = radial(48f, 58f, 50f, Color.argb(128, 255, 150, 40), Color.TRANSPARENT)
        c.drawRect(0f, 0f, 96f, 96f, paint); paint.shader = null
        fun tongue(x: Float, base: Float, w: Float, h: Float, phase: Float) {
            val sway = sin(t * 2.6f + phase) * w * .55f
            val tx = x + sway; val ty = base - h * (1f + .08f * sin(t * 4.1f + phase * 2))
            path.reset(); path.moveTo(x - w, base)
            path.cubicTo(x - w, base - h * .45f, x + sway * .35f - w * .25f, base - h * .7f, tx, ty)
            path.cubicTo(x + sway * .35f + w * .25f, base - h * .7f, x + w, base - h * .45f, x + w, base)
            path.close(); c.drawPath(path, paint)
        }
        fun layer(scale: Float, dy: Float, colors: IntArray) {
            c.save(); c.translate(48f, 64f + dy); c.scale(scale, scale); c.translate(-48f, -64f)
            paint.shader = linear(0f, 18f, 0f, 88f, colors, floatArrayOf(0f, .5f, 1f))
            tongue(26f, 60f, 7f, 26f, 0f); tongue(37f, 56f, 8f, 38f, 1.3f)
            tongue(48f, 54f, 10f, 48f, 2.1f); tongue(59f, 56f, 8f, 36f, 3.4f); tongue(70f, 60f, 7f, 25f, 4.2f)
            c.drawOval(23f, 41f, 73f, 87f, paint); paint.shader = null; c.restore()
        }
        layer(1f, 0f, intArrayOf(Color.rgb(255,176,46), Color.rgb(255,90,31), Color.rgb(165,15,15)))
        layer(.78f, 5f, intArrayOf(Color.rgb(255,240,160), Color.rgb(255,194,58), Color.rgb(255,122,26)))
        val blink = if (t % 3.2f < .14f) .12f else 1f; val look = sin(t * .9f) * 1.4f
        for (x in floatArrayOf(38f, 58f)) {
            paint.color = Color.rgb(255,250,240); c.drawOval(x - 5.6f, 64f - 7f * blink, x + 5.6f, 64f + 7f * blink, paint)
            paint.color = Color.rgb(42,18,8); c.drawOval(x + look - 2.6f, 65f - 3.4f * blink, x + look + 2.6f, 65f + 3.4f * blink, paint)
        }
        paint.color = Color.rgb(122,29,10); paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.4f; paint.strokeCap = Paint.Cap.ROUND
        path.reset(); path.moveTo(31f,55f); path.lineTo(43f,58f); path.moveTo(65f,55f); path.lineTo(53f,58f); c.drawPath(path,paint)
        path.reset(); path.moveTo(41f,79f); path.quadTo(48f,84f,55f,79f); c.drawPath(path,paint); paint.style = Paint.Style.FILL
        if (dt > 0 && particles.size < 26 && random.nextFloat() < dt * 14f * (1f + count / 40f))
            particles += Particle(30f + random.nextFloat()*36f, 44f + random.nextFloat()*10f, (random.nextFloat()-.5f)*10f, -(18f+random.nextFloat()*26f), .9f+random.nextFloat()*.8f, random.nextFloat()*1.8f+.9f)
        particles.removeAll { p ->
            p.life += dt; p.x += p.vx*dt + sin(p.life*8+p.max*5)*.25f; p.y += p.vy*dt
            val a = (1-p.life/p.max).coerceIn(0f,1f); paint.color = Color.argb((255*a).toInt(),255,(150+90*a).toInt(),(40*a).toInt())
            c.drawCircle(p.x,p.y,p.r*(.5f+a),paint); p.life > p.max
        }
    }

    private data class Bill(val x: Float, val y: Float, val rotation: Float, val row: Int)
    private val pile = buildList {
        val r = Random(3)
        intArrayOf(6,5,5,4,3,2,1).forEachIndexed { row, n -> repeat(n) { j ->
            add(Bill(48f+(j-(n-1)/2f)*min(15f,64f/n)+(r.nextFloat()-.5f)*3f,80f-row*6.4f+r.nextFloat()*1.5f,(r.nextFloat()-.5f)*.38f,row))
        } }
    }
    private fun bill(c: Canvas, b: Bill, char: Float, drop: Float, alpha: Float) {
        c.save(); c.translate(b.x,b.y+drop); c.rotate(b.rotation*180f/PI.toFloat()); paint.alpha=(alphaValue*alpha).toInt()
        paint.shader=linear(-14f,-5f,14f,5f,intArrayOf(Color.rgb(111,202,133),Color.rgb(47,125,69))); c.drawRoundRect(-14f,-5.5f,14f,5.5f,1.5f,1.5f,paint);paint.shader=null
        paint.style=Paint.Style.STROKE;paint.strokeWidth=.8f;paint.color=Color.argb(180,230,255,235);c.drawRoundRect(-12f,-3.8f,12f,3.8f,1f,1f,paint);paint.style=Paint.Style.FILL
        paint.color=Color.argb(128,20,70,35);c.drawCircle(0f,0f,3.4f,paint);paint.color=Color.rgb(234,255,238);paint.textSize=5f;paint.textAlign=Paint.Align.CENTER;c.drawText("₹",0f,1.8f,paint)
        if(char>0){paint.color=Color.argb((235*char).toInt(),18,14,12);c.drawRoundRect(-14f,-5.5f,14f,5.5f,1.5f,1.5f,paint);paint.style=Paint.Style.STROKE;paint.strokeWidth=1.2f;paint.color=Color.argb((255*min(1f,char*(1-char)*4+.25f*char)).toInt(),255,150,40);c.drawRoundRect(-14f,-5.5f,14f,5.5f,1.5f,1.5f,paint);paint.style=Paint.Style.FILL}
        paint.alpha=alphaValue;c.restore()
    }
    private fun drawMoney(c: Canvas,t:Float,dt:Float){
        val heat=min(1f,count/60f);val period=22f;val u=(t%period)/period;val refill=u>=.8f;val visible=if(refill)pile.size*((u-.8f)/.2f) else pile.size*(1-u/.8f);val n=ceil(visible).toInt().coerceIn(0,pile.size);val ash=if(refill)1-(u-.8f)/.2f else u/.8f
        paint.color=Color.rgb(28,24,22);c.drawOval(24f-16*ash,80f-3*ash,72f+16*ash,86f+3*ash,paint)
        var topY=84f;var left=48f;var right=48f
        repeat(n){i->val b=pile[i];val ch=if(refill)0f else ((i-(visible-5))/5).coerceIn(0f,1f);val fresh=refill&&i==n-1;val fraction=if(fresh)1-(visible-floor(visible)).let{if(it==0f)1f else it}else 0f;bill(c,b,ch,if(fresh)-fraction*22 else 0f,if(fresh)1-fraction*.6f else 1f);if(i>=n-5)topY=min(topY,b.y)}
        for(i in max(0,n-5) until n){left=min(left,pile[i].x);right=max(right,pile[i].x)};val topX=(left+right)/2;val fi=if(n<1).2f else if(refill).45f else 1f
        paint.shader=radial(topX,topY-4,28f,Color.argb((140*fi).toInt(),255,140,30),Color.TRANSPARENT);c.drawRect(0f,0f,96f,96f,paint);paint.shader=null
        val fw=max(8f,right-left+16);var x=topX-fw/2
        while(x<=topX+fw/2){val edge=1-abs(x-topX)/(fw/2)*.6f;val fh=(7+10*abs(sin(t*7+x*.9f)))*edge*fi*(1+.4f*heat);paint.color=Color.argb(215,255,100+(90*sin(t*6+x).pow(2)).toInt(),25);path.reset();path.moveTo(x-3,topY+1);path.quadTo(x-1.5f+sin(t*5+x),topY-fh*.6f,x+sin(t*4+x)*2,topY-fh);path.quadTo(x+1.5f,topY-fh*.5f,x+3,topY+1);path.close();c.drawPath(path,paint);x+=5}
        if(dt>0&&n>0&&particles.size<70&&random.nextFloat()<dt*(5+26*heat))particles+=Particle(topX+(random.nextFloat()-.5f)*fw,topY-6,(random.nextFloat()-.5f)*6+sin(t)*2,-(8+random.nextFloat()*8),2+random.nextFloat()*1.5f,3f,0)
        if(dt>0&&random.nextFloat()<dt*8)particles+=Particle(topX+(random.nextFloat()-.5f)*fw,topY-2,(random.nextFloat()-.5f)*14,-(6+random.nextFloat()*14),1.6f+random.nextFloat(),.8f+random.nextFloat(),1)
        particles.removeAll{p->p.life+=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;val a=(1-p.life/p.max).coerceIn(0f,1f);if(p.kind==0){val g=(155-95*heat).toInt();paint.color=Color.argb(((.16f+.3f*heat)*a*255).toInt(),g,g,g-3);c.drawCircle(p.x,p.y,3+p.life*(5+9*heat),paint)}else{paint.color=Color.argb((255*a).toInt(),40,36,34);c.drawRect(p.x,p.y,p.x+p.r,p.y+p.r*.7f,paint)};p.life>p.max}
    }

    private fun drawHeart(c:Canvas,t:Float){val ph=(t%1.1f)/1.1f;val beat=when{ph<.14f->1+.18f*ph/.14f;ph<.28f->1.18f-.18f*(ph-.14f)/.14f;ph<.42f->1+.12f*(ph-.28f)/.14f;ph<.5f->1.12f-.12f*(ph-.42f)/.08f;else->1f};c.save();c.scale(2f,2f);paint.style=Paint.Style.STROKE;paint.strokeWidth=1.5f;paint.color=Color.argb((180*(1-ph)).toInt(),229,72,77);c.drawCircle(24f,25f,11*(.8f+1.2f*ph),paint);paint.style=Paint.Style.FILL;c.translate(24f,25f);c.scale(beat,beat);c.translate(-24f,-25f);paint.color=Color.rgb(229,72,77);path.reset();path.moveTo(24f,40f);path.cubicTo(8f,28f,6f,16f,14f,11f);path.cubicTo(19f,8f,23f,11f,24f,15f);path.cubicTo(25f,11f,29f,8f,34f,11f);path.cubicTo(42f,16f,40f,28f,24f,40f);path.close();c.drawPath(path,paint);c.restore()}

    private fun brainPath():Path=Path().apply{moveTo(14f,44f);cubicTo(6f,36f,8f,20f,24f,12f);cubicTo(36f,5f,60f,4f,74f,11f);cubicTo(90f,18f,96f,32f,90f,44f);cubicTo(86f,52f,76f,54f,68f,54f);cubicTo(64f,60f,54f,62f,46f,58f);cubicTo(40f,55f,34f,56f,28f,54f);cubicTo(20f,52f,16f,50f,14f,44f);close()}
    private fun makeFolds():List<List<PointF>>{val r=Random(5);return List(24){val x=17+r.nextFloat()*65;val y=13+r.nextFloat()*35;List(5){k->PointF(x+sin(k*1.7f+r.nextFloat())*(3+k),y+k*2.1f+cos(k+r.nextFloat())*2)}}}
    private fun drawBrain(c:Canvas,t:Float,dt:Float){
        c.save();c.translate(4f,8f);c.scale(.92f,.92f);paint.shader=linear(50f,50f,62f,70f,intArrayOf(Color.rgb(217,138,152),Color.rgb(184,96,111)));path.reset();path.moveTo(50f,50f);path.quadTo(53f,62f,49f,70f);path.lineTo(58f,70f);path.quadTo(63f,60f,64f,50f);path.close();c.drawPath(path,paint);paint.shader=linear(60f,46f,86f,62f,intArrayOf(Color.rgb(228,160,171),Color.rgb(194,112,127)));c.drawOval(58.5f,46f,89.5f,62f,paint)
        val brain=brainPath();val wob=sin(t*2)*.012f;c.save();c.translate(50f,54f);c.scale(1-wob,1+wob*2);c.translate(-50f,-54f);paint.shader=linear(20f,4f,70f,60f,intArrayOf(Color.rgb(246,188,198),Color.rgb(234,154,171),Color.rgb(201,104,125)),floatArrayOf(0f,.5f,1f));c.drawPath(brain,paint);paint.shader=null
        c.save();c.clipPath(brain);paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND;paint.strokeJoin=Paint.Join.ROUND
        folds.forEach{f->path.reset();path.moveTo(f[0].x,f[0].y);for(k in 1 until f.size)path.quadTo(f[k-1].x,f[k-1].y,f[k].x,f[k].y);paint.color=Color.argb(190,150,52,82);paint.strokeWidth=1.5f;c.drawPath(path,paint);c.save();c.translate(-.9f,-.9f);paint.color=Color.argb(140,255,232,238);paint.strokeWidth=.9f;c.drawPath(path,paint);c.restore()}
        paint.color=Color.argb(215,120,36,66);paint.strokeWidth=2.2f;path.reset();path.moveTo(56f,6f);path.cubicTo(52f,16f,58f,24f,50f,36f);c.drawPath(path,paint);path.reset();path.moveTo(26f,40f);path.cubicTo(38f,38f,52f,40f,66f,30f);c.drawPath(path,paint);paint.style=Paint.Style.FILL;paint.shader=radial(34+sin(t)*7,16f,28f,Color.argb(120,255,255,255),Color.TRANSPARENT);c.drawRect(0f,0f,100f,70f,paint);paint.shader=null;c.restore();c.restore()
        val xs=floatArrayOf(28f,48f,66f);val ys=floatArrayOf(53f,58f,53f);val ls=floatArrayOf(13f,17f,11f);val pc=min(1f,.6f+count/60f)
        xs.indices.forEach{i->val period=2.6f-i*.15f;val ph=((t+i*.9f)%period)/period;val len=if(ph<.7f)ls[i]*pc*(ph/.7f).pow(.8f) else ls[i]*pc;if(ph<.78f){val w=3.4f-ph*1.12f;paint.shader=linear(xs[i]-3,0f,xs[i]+3,0f,intArrayOf(Color.rgb(217,115,155),Color.rgb(255,169,200),Color.rgb(217,115,155)),floatArrayOf(0f,.5f,1f));path.reset();path.moveTo(xs[i]-w-1.5f,ys[i]-2);path.quadTo(xs[i]-w,ys[i]+len*.5f,xs[i]-2.4f,ys[i]+len);path.arcTo(xs[i]-2.4f,ys[i]+len-2.4f,xs[i]+2.4f,ys[i]+len+2.4f,180f,-180f,false);path.quadTo(xs[i]+w,ys[i]+len*.5f,xs[i]+w+1.5f,ys[i]-2);path.close();c.drawPath(path,paint);paint.shader=null}else{val f=(ph-.78f)/.22f;val fy=ys[i]+len+f*f*(74-ys[i]-len);if(fy<72){paint.color=Color.rgb(255,158,195);c.drawOval(xs[i]-2.6f,fy-3.4f,xs[i]+2.6f,fy+3.4f,paint)}}}
        val pw=14+min(28f,count*.5f);paint.shader=linear(0f,66f,0f,76f,intArrayOf(Color.rgb(255,158,195),Color.rgb(194,79,127)));c.drawOval(48-pw,67.4f,48+pw,74.6f,paint);paint.shader=null;c.restore()
    }
    private fun drawSimple(c:Canvas){paint.color=Color.rgb(42,42,50);c.drawRoundRect(8f,30f,88f,66f,18f,18f,paint);paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=Color.rgb(107,106,112);c.drawRoundRect(8f,30f,88f,66f,18f,18f,paint);paint.style=Paint.Style.FILL;paint.textAlign=Paint.Align.CENTER;paint.textSize=22f;paint.color=Color.rgb(242,240,234);c.drawText(count.toString(),48f,56f,paint)}

    override fun start(){if(running)return;running=true;startedAt=SystemClock.uptimeMillis()-(staticTime*1000).toLong();lastAt=startedAt;scheduleSelf(tick,SystemClock.uptimeMillis()+33)}
    override fun stop(){running=false;unscheduleSelf(tick);lastAt=0;invalidateSelf()}
    override fun isRunning()=running
    override fun setAlpha(alpha:Int){alphaValue=alpha;invalidateSelf()}
    override fun setColorFilter(filter:ColorFilter?){paint.colorFilter=filter;invalidateSelf()}
    @Deprecated("Deprecated in Java") override fun getOpacity()=PixelFormat.TRANSLUCENT
    override fun getIntrinsicWidth()=96
    override fun getIntrinsicHeight()=96
    private data class Particle(var x:Float,var y:Float,val vx:Float,val vy:Float,val max:Float,val r:Float,val kind:Int=0,var life:Float=0f)
}
