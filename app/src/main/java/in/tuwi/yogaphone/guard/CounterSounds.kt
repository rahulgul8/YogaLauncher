package `in`.tuwi.yogaphone.guard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Short, locally synthesised cues. No recording, network, looping, or bundled media. */
class CounterSounds(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val loaded = mutableSetOf<Int>()
    private val clips: Map<GuardStyle, Int>
    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded += id }
        clips = GuardStyle.entries.filter { it != GuardStyle.SIMPLE }.associateWith { style -> pool.load(wavFile(style).path, 1) }
    }

    fun play(style: GuardStyle, setting: CounterSound, milestone: Boolean = false) {
        if (!CounterLogic.shouldPlay(setting, audio.ringerMode, audio.getStreamVolume(AudioManager.STREAM_MUSIC))) return
        val id = clips[style] ?: return
        if (id !in loaded) return
        val volume = when (setting) { CounterSound.OFF -> 0f; CounterSound.SUBTLE -> .3f; CounterSound.FULL -> if (milestone) 1f else .8f }
        pool.play(id, volume, volume, 1, 0, if (milestone && setting == CounterSound.FULL) .9f else 1f)
    }
    fun release() = pool.release()

    private fun wavFile(style: GuardStyle): File {
        val name = when(style){GuardStyle.FIRE_HEAD->"crackle";GuardStyle.MONEY_BURNING->"crinkle";GuardStyle.HEARTBEAT->"lub-dub";GuardStyle.BRAIN_MELT->"drip";GuardStyle.SIMPLE->"silent"}
        val file = File(context.cacheDir, "counter-$name-v1.wav")
        if (!file.exists()) file.writeBytes(wav(style))
        return file
    }
    private fun wav(style: GuardStyle): ByteArray {
        val rate=16_000;val seconds=.42;val samples=(rate*seconds).toInt();val random=Random(style.ordinal+91)
        val pcm=ShortArray(samples){i->val t=i.toDouble()/rate;val env=exp(-t*8);val v=when(style){
            GuardStyle.FIRE_HEAD -> (random.nextDouble()*2-1)*env*(.35+.65*sin(2*PI*37*t).let{it*it})
            GuardStyle.MONEY_BURNING -> ((random.nextDouble()*2-1)*.45+sin(2*PI*(900-500*t)*t)*.3)*env
            GuardStyle.HEARTBEAT -> {val a=exp(-((t-.06)/.035).let{it*it})+ .75*exp(-((t-.23)/.045).let{it*it});sin(2*PI*72*t)*a}
            GuardStyle.BRAIN_MELT -> sin(2*PI*(520-360*t)*t)*exp(-((t-.05)/.12).let{it*it})
            GuardStyle.SIMPLE -> 0.0};(v.coerceIn(-1.0,1.0)*Short.MAX_VALUE*.65).toInt().toShort()}
        val dataSize=pcm.size*2;val b=ByteBuffer.allocate(44+dataSize).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36+dataSize).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1.toShort()).putShort(1.toShort()).putInt(rate).putInt(rate*2).putShort(2.toShort()).putShort(16.toShort()).put("data".toByteArray()).putInt(dataSize);pcm.forEach { b.putShort(it) };return b.array()
    }
}
