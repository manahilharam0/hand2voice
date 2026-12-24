package com.lr.hand2voice

import android.content.Context
import android.media.MediaPlayer
import java.io.File
import java.io.FileOutputStream

class AudioCacheManager(private val context: Context) {

    private val cacheDir = File(context.filesDir, "voice_cache").also { it.mkdirs() }

    fun isCached(text: String): Boolean {
        if (getCacheFile(text).exists()) return true
        return isInAssets(text)
    }

    fun getCacheFile(text: String): File {
        val safeName = text.trim().replace(" ", "-").replace("/", "-")
        return File(cacheDir, "$safeName.mp3")
    }

    private fun getAssetFileName(text: String): String {
        return text.trim().replace(" ", "-").replace("/", "-") + ".mp3"
    }

    private fun isInAssets(text: String): Boolean {
        return try {
            val fileName = getAssetFileName(text)
            val list = context.assets.list("voice_cache") ?: return false
            list.contains(fileName)
        } catch (e: Exception) {
            false
        }
    }

    private fun copyFromAssetsToCache(text: String): File? {
        return try {
            val fileName = getAssetFileName(text)
            val outFile = getCacheFile(text)
            if (!outFile.exists()) {
                val inputStream = context.assets.open("voice_cache/$fileName")
                FileOutputStream(outFile).use { output ->
                    inputStream.copyTo(output)
                }
                inputStream.close()
            }
            outFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun playAudio(text: String, onComplete: (() -> Unit)? = null) {
        var file = getCacheFile(text)

        if (!file.exists()) {
            val copied = copyFromAssetsToCache(text)
            if (copied != null) {
                file = copied
            } else {
                onComplete?.invoke()
                return
            }
        }

        val player = MediaPlayer()
        try {
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.start()
            player.setOnCompletionListener {
                it.release()
                onComplete?.invoke()
            }
        } catch (e: Exception) {
            player.release()
            e.printStackTrace()
            onComplete?.invoke()
        }
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    fun getCacheSize(): String {
        val bytes = cacheDir.listFiles()?.sumOf { it.length() } ?: 0
        return when {
            bytes < 1024 -> "${bytes}B"
            bytes < 1024 * 1024 -> "${bytes / 1024}KB"
            else -> "${bytes / (1024 * 1024)}MB"
        }
    }

    companion object {
        val COMMON_URDU_WORDS = listOf(
            "آب", "آباد", "آپ", "آج", "آدمی", "آرام", "آسان", "آسمان",
            "آنا", "آواز", "آنکھ", "آگ", "آگے", "آٹھ", "ابھی", "ابا",
            "اچھا", "اچھی", "اچھے", "اداس", "ادھر", "اردو", "ارادہ",
            "استاد", "اسکول", "اکیلا", "اکیلی", "اللہ", "امی", "امید",
            "انسان", "انتظار", "اوپر", "ایک", "ایسا", "ایسی",
            "باپ", "بات", "باتیں", "باہر", "بارش", "بازار",
            "بچہ", "بچی", "بچے", "بڑا", "بڑی", "بڑے",
            "بھائی", "بھوک", "بہت", "بہن", "بہتر",
            "بیٹا", "بیٹی", "بیمار", "بیٹھنا", "بولنا",
            "پانی", "پاس", "پاکستان", "پڑھنا", "پرانا",
            "پہلے", "پیار", "پیسہ", "پیٹ",
            "تعلیم", "تکلیف", "تھکا", "تھکی",
            "جانا", "جلدی", "جگہ", "جواب", "جھوٹ",
            "چائے", "چاہنا", "چلنا", "چھوٹا", "چھوٹی",
            "خاندان", "خوش", "خوشی", "خط", "خیال",
            "دروازہ", "دل", "دوست", "دودھ", "دیکھنا", "دھوپ",
            "ذہین", "رات", "رونا", "روٹی",
            "زندگی", "زمین", "سبزی", "سرد", "سکول",
            "سمجھنا", "سوچنا", "سونا", "سوال",
            "شہر", "صبح", "صحت", "طالب",
            "عورت", "غریب", "فکر", "قریب",
            "کام", "کتاب", "کبھی", "کچھ", "کرنا", "کل",
            "کھانا", "کھیلنا", "کیسے", "کیا",
            "گانا", "گھر", "گرم",
            "لڑکا", "لڑکی", "لکھنا",
            "مدد", "مرد", "مسجد", "مسئلہ", "ملنا", "ماں",
            "موسم", "نام", "نماز", "نہانا", "نہیں",
            "وقت", "ہاتھ", "ہنسنا", "ہونا", "یاد", "یہاں",
            "سلام", "خدا حافظ", "شکریہ", "معاف کرنا", "ہاں", "نہیں",
            "ٹھیک ہے", "کوئی بات نہیں", "براہ کرم", "خوش آمدید",
            "السلام علیکم", "وعلیکم السلام", "جی ہاں", "جی نہیں",
            "اچھا لگا", "مجھے نہیں پتا", "سمجھ نہیں آیا",
            "دوبارہ بولیں", "آہستہ بولیں",
            "یونیورسٹی", "کالج", "طالب علم", "طالبہ", "پروفیسر",
            "لیکچر", "کلاس", "امتحان", "نتیجہ", "داخلہ",
            "فیس", "ڈگری", "سمسٹر", "اسائنمنٹ", "پروجیکٹ",
            "لائبریری", "ہاسٹل", "کینٹین", "لیب", "ڈیپارٹمنٹ",
            "سی جی پی اے", "پاس", "فیل", "ریسرچ", "تھیسس",
            "وائس چانسلر", "رجسٹرار", "فیکلٹی", "شعبہ",
            "سرگودھا", "لاہور", "کراچی", "اسلام آباد", "پشاور",
            "ملتان", "فیصل آباد", "راولپنڈی", "گوجرانوالہ", "سیالکوٹ",
            "حیدرآباد", "کوئٹہ", "بہاولپور", "سکھر", "لاڑکانہ",
            "شیخوپورہ", "جھنگ", "گجرات", "ساہیوال", "مردان",
            "اٹک", "چکوال", "خوشاب", "میانوالی", "بھکر",
            "ڈیرہ غازی خان", "رحیم یار خان", "ٹوبہ ٹیک سنگھ",
            "مجھے بھوک لگی ہے", "پانی چاہیے", "مدد کریں",
            "ڈاکٹر بلاؤ", "میں ٹھیک ہوں", "میں بیمار ہوں",
            "گھر جانا ہے", "کھانا کھانا ہے", "نماز کا وقت",
            "شکریہ آپ کا", "خوش رہیں",
            "ایک", "دو", "تین", "چار", "پانچ",
            "چھ", "سات", "آٹھ", "نو", "دس",
            "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ", "اتوار",
            "صبح", "دوپہر", "شام", "رات", "آج", "کل", "پرسوں",
            "دادا", "دادی", "نانا", "نانی", "چاچا", "چاچی",
            "ماموں", "خالہ", "پھوپھی", "بھابھی", "داماد", "بہو",
            "بھائی", "بہن", "ابو", "امی"
        )
    }
}