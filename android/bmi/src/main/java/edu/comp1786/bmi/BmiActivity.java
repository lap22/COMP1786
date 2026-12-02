package edu.comp1786.bmi;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.text.*;
import android.widget.*;
import java.util.Locale;

public class BmiActivity extends Activity {
    private EditText weight,height;
    private TextView result;
    private Spinner weightUnit,heightUnit;
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(24),dp(24),dp(24),dp(24));scroll.addView(page);setContentView(scroll);
        TextView title=new TextView(this);title.setText("BMI Calculator");title.setTextSize(28);page.addView(title);
        TextView intro=new TextView(this);intro.setText("Adult BMI estimate. Choose units and enter your measurements.");page.addView(intro);
        weight=field(page,"Weight");weightUnit=units(page,new String[]{"kg","lb"});height=field(page,"Height");heightUnit=units(page,new String[]{"cm","m","in"});
        Button calculate=new Button(this);calculate.setText("Calculate BMI");page.addView(calculate);
        result=new TextView(this);result.setTextSize(23);result.setPadding(dp(12),dp(20),dp(12),dp(20));result.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);page.addView(result);
        TextView note=new TextView(this);note.setText("BMI is a screening estimate, not a diagnosis. Adult categories do not apply to children or pregnancy, and do not distinguish muscle from body fat.");page.addView(note);
        calculate.setOnClickListener(v->{
            result.setText("Please check the measurements above.");result.setTextColor(Color.rgb(159,35,44));result.setBackgroundColor(Color.TRANSPARENT);weight.setError(null);height.setError(null);
            double w,h;
            try{w=Double.parseDouble(weight.getText().toString().trim());}catch(Exception e){weight.setError("Enter a valid number");return;}
            try{h=Double.parseDouble(height.getText().toString().trim());}catch(Exception e){height.setError("Enter a valid number");return;}
            double kg=BmiMath.kilograms(w,weightUnit.getSelectedItem().toString()),metres=BmiMath.metres(h,heightUnit.getSelectedItem().toString());
            if(!Double.isFinite(kg)||kg<20||kg>500){weight.setError("Weight must be between 20 and 500 kg (or equivalent)");return;}
            if(!Double.isFinite(metres)||metres<0.5||metres>2.5){height.setError("Height must be between 0.5 and 2.5 m (or equivalent)");return;}
            double bmi=kg/(metres*metres);String category=BmiMath.category(bmi);
            result.setText(String.format(Locale.getDefault(),"BMI %.2f\n%s",bmi,category));result.setTextColor(Color.WHITE);result.setBackgroundColor(bmi<18.5?Color.rgb(32,86,150):bmi<25?Color.rgb(26,105,69):bmi<30?Color.rgb(139,83,0):Color.rgb(159,35,44));
        });
    }
    private EditText field(LinearLayout page,String caption){TextView text=new TextView(this);text.setText(caption);page.addView(text);EditText edit=new EditText(this);edit.setContentDescription(caption);edit.setMinHeight(dp(48));edit.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);page.addView(edit);return edit;}
    private Spinner units(LinearLayout page,String[] values){Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values));spinner.setMinimumHeight(dp(48));page.addView(spinner);return spinner;}
}
