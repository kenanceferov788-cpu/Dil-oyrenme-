package az.diloyren.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this)
        tv.text = "SALAM! TETBIQ ISLEYIR!"
        tv.textSize = 24f
        tv.setPadding(60, 200, 60, 60)
        setContentView(tv)
    }
}
