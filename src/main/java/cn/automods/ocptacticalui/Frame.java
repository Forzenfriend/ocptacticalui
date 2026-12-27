package cn.automods.ocptacticalui;

final class Frame {
    boolean ocp;
    SurvivalHud.Reading mind,insight,water,fatigue;
    float sanity=-1,plate=-1,back=-1,breath=-1;
    WarfarePlates plates=WarfarePlates.NONE;
    int inspiration=-1;
    Words voice;
    String speaker="",group="",radio="",stats="";
    void prepare(){
        if(voice!=null){
            radio=voice.get();
            if(!group.isEmpty())radio+="  "+group;
            if(!speaker.isEmpty())radio+="  "+speaker;
        }
        if(mind==null && sanity>=0)stats+="   "+Words.SAN.get()+" "+Math.round(100*sanity)+"%";
        if(insight==null && inspiration>=0)stats+="   "+Words.INS.get()+" "+inspiration;
        if(breath>=0 && breath<.995f)stats+="   "+Words.STA.get()+" "+Math.round(100*breath)+"%";
        if(plate>=0)stats+="   "+Words.FRONT.get()+" "+Math.round(plate)+"%";
        if(back>=0)stats+="   "+Words.BACK.get()+" "+Math.round(back)+"%";
        if(!ocp && plates.points()>0)stats+="   "+Words.AP.get()+" "+Math.max(1,Math.round(plates.points()));
    }
}
