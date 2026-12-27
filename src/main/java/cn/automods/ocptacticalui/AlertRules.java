// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

final class AlertRules {
    static boolean sanity(float sane,int percent) {
        return percent>0 && sane>=0 && sane<=1 && Math.round(sane*100)<=percent;
    }
    static boolean food(int level,int limit){
        return limit>0 && level>=0 && level<=limit;
    }
    static boolean water(SurvivalHud.Reading reading,int limit){
        return reading!=null && limit>0 && (long)reading.current()*20<=(long)reading.maximum()*limit;
    }
    static boolean continuous(int id){return id==0 || id==2 || id==11 || id==12 || id==13;}
    static int bullets(Words mode){
        if(mode==Words.AUTO)return 5;
        if(mode==Words.BURST)return 3;
        if(mode==Words.SEMI)return 1;
        return 0;
    }
}
