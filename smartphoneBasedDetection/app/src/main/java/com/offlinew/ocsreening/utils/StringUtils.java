package com.offlinew.ocsreening.utils;

public class StringUtils {

    public static String unnullifyString(String str){
        if(str == null)
            str = "";
        return str;
    }

}
