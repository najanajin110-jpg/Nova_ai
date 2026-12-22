package ir.nova.amar

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.MediaStore
import java.text.DecimalFormat

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("amar_data", MODE_PRIVATE) }
    private val headers = mutableListOf("شرح", "تعداد", "مبلغ")
    private val rows = mutableListOf<MutableList<String>>()
    private lateinit var table: LinearLayout
    private val fmt = DecimalFormat("#,##0.##")
    private var pendingCsv = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        load()
        val root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(12,12,12,12); setBackgroundColor(Color.rgb(247,248,250)) }
        root.addView(TextView(this).apply { text="▦  آمار کنترل اموال"; textSize=23f; typeface=Typeface.DEFAULT_BOLD; gravity=Gravity.CENTER; setTextColor(Color.rgb(25,48,75)); setPadding(4,12,4,16) })
        val actions=LinearLayout(this).apply { gravity=Gravity.CENTER }
        button(actions,"＋ ردیف") { rows.add(MutableList(headers.size){""}); save(); renderTable() }
        button(actions,"＋ ستون") { headers.add("ستون ${headers.size+1}"); rows.forEach{it.add("")}; save(); renderTable() }
        button(actions,"− ردیف") { if(rows.size>1) rows.removeAt(rows.lastIndex); save(); renderTable() }
        button(actions,"− ستون") { if(headers.size>2) { headers.removeAt(headers.lastIndex); rows.forEach{it.removeAt(it.lastIndex)}; save(); renderTable() } }
        root.addView(actions)
        val scroll=HorizontalScrollView(this)
        table=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(table)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val bottom=LinearLayout(this).apply{gravity=Gravity.CENTER}
        button(bottom,"خروجی اکسل") { exportCsv() }
        button(bottom,"تصویر و اشتراک") { exportImage() }
        root.addView(bottom)
        setContentView(root)
        renderTable()
    }

    private fun button(parent:LinearLayout,label:String,action:()->Unit) {
        parent.addView(Button(this).apply{text=label;textSize=10f;setOnClickListener{action()}},LinearLayout.LayoutParams(0,-2,1f))
    }
    private fun cellParams()=LinearLayout.LayoutParams(145,-2).apply{setMargins(2,2,2,2)}
    private fun header(s:String)=TextView(this).apply{text=s;gravity=Gravity.CENTER;textSize=13f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE);setBackgroundColor(Color.rgb(37,64,91));setPadding(8,14,8,14)}

    private fun renderTable() {
        table.removeAllViews()
        val top=LinearLayout(this)
        headers.forEach{top.addView(header(it),cellParams())}
        top.addView(header("جمع ردیف"),cellParams()); table.addView(top)
        rows.forEachIndexed{ri,row->
            val line=LinearLayout(this)
            headers.forEachIndexed{ci,_->
                val edit=EditText(this).apply{
                    setSingleLine(true);gravity=Gravity.CENTER;textSize=14f;setText(row.getOrElse(ci){""})
                    inputType=if(ci==0) android.text.InputType.TYPE_CLASS_TEXT else android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                    setBackgroundColor(if(ri%2==0) Color.WHITE else Color.rgb(238,243,248));setPadding(5,8,5,8)
                    addTextChangedListener(object:android.text.TextWatcher{
                        override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                        override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){if(ri<rows.size&&ci<rows[ri].size){rows[ri][ci]=s.toString();updateTotals();save()}}
                        override fun afterTextChanged(s:android.text.Editable?){}
                    })
                }
                line.addView(edit,cellParams())
            }
            line.addView(TextView(this).apply{tag="sum$ri";gravity=Gravity.CENTER;textSize=14f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.rgb(20,92,70));setBackgroundColor(Color.rgb(225,241,235));setPadding(8,14,8,14)},cellParams())
            table.addView(line)
        }
        table.addView(TextView(this).apply{tag="grand";textSize=18f;typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.END;setTextColor(Color.rgb(25,48,75));setPadding(12,18,12,18)})
        updateTotals()
    }
    private fun updateTotals(){
        rows.forEachIndexed{ri,row->(table.getChildAt(ri+1) as? LinearLayout)?.let{(it.getChildAt(headers.size) as? TextView)?.text=fmt.format(row.drop(1).sumOf{x->x.toDoubleOrNull()?:0.0})}}
        val total=rows.sumOf{r->r.drop(1).sumOf{x->x.toDoubleOrNull()?:0.0}}
        (table.getChildAt(table.childCount-1) as? TextView)?.text="جمع کل:  ${fmt.format(total)}"
    }
    private fun save(){prefs.edit().putString("headers",headers.joinToString("\u001f")).putString("rows",rows.joinToString("\u001e"){it.joinToString("\u001f")}).apply()}
    private fun load(){
        prefs.getString("headers",null)?.let{headers.clear();headers.addAll(it.split("\u001f"))}
        prefs.getString("rows",null)?.let{s->rows.clear();s.split("\u001e").filter{it.isNotEmpty()}.forEach{rows.add(it.split("\u001f").toMutableList())}}
        if(rows.isEmpty())repeat(5){rows.add(MutableList(headers.size){""})}
        rows.forEach{while(it.size<headers.size)it.add("")}
    }
    private fun exportCsv(){
        pendingCsv=(listOf(headers+"جمع ردیف")+rows.map{r->r+r.drop(1).sumOf{x->x.toDoubleOrNull()?:0.0}.toString()}).joinToString("\n"){line->line.joinToString(","){ "\"" + it.replace("\"","'") + "\"" }}
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="text/csv";putExtra(Intent.EXTRA_TITLE,"amar-kontrol-amval.csv")},10)
    }
    @Deprecated("Legacy document picker callback")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==10&&resultCode==RESULT_OK)data?.data?.let{uri->contentResolver.openOutputStream(uri)?.use{it.write(("\uFEFF"+pendingCsv).toByteArray(Charsets.UTF_8))};Toast.makeText(this,"فایل ذخیره شد",Toast.LENGTH_SHORT).show()}}
    private fun exportImage(){
        val bitmap=Bitmap.createBitmap(table.width.coerceAtLeast(1),table.height.coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        table.draw(Canvas(bitmap))
        val uri=MediaStore.Images.Media.insertImage(contentResolver,bitmap,"آمار کنترل اموال","جدول آمار کنترل اموال")
        if(uri!=null){val share=Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,android.net.Uri.parse(uri));addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)};startActivity(Intent.createChooser(share,"اشتراک تصویر جدول"))}
    }
}
