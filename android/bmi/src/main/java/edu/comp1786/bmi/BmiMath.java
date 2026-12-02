package edu.comp1786.bmi;
public final class BmiMath {
    private BmiMath(){}
    public static double kilograms(double value,String unit){return unit.equals("lb")?value*0.45359237:value;}
    public static double metres(double value,String unit){return unit.equals("cm")?value/100:unit.equals("in")?value*0.0254:value;}
    public static String category(double bmi){return bmi<18.5?"Underweight":bmi<25?"Healthy weight":bmi<30?"Overweight":"Obesity";}
}
