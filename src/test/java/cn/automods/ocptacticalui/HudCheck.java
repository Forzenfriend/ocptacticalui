package cn.automods.ocptacticalui;
public final class HudCheck {
    public static void main(String[] args){
        if (SurvivalIcon.forWarning(Words.UNSTABLE) != SurvivalIcon.SANITY
            || SurvivalIcon.forWarning(Words.HUNGRY) != SurvivalIcon.FOOD
            || SurvivalIcon.forWarning(Words.THIRST) != SurvivalIcon.WATER
            || java.util.Arrays.stream(Words.values()).filter(w -> SurvivalIcon.forWarning(w) != null).count() != 3)
            throw new AssertionError("survival warning icon routing");
        System.out.println("Distinct sanity, water and hunger symbols verified");
        var sane=SurvivalHud.Reading.from(3750,12500,true);
        if(!sane.label().equals("37.5/125") || !AlertRules.sanity(sane.fraction(),30)
           || !SurvivalHud.Reading.from(10000,10000,true).label().equals("100/100")
           || SurvivalHud.Reading.from(0,0,true)!=null || SurvivalHud.Reading.from(-1,20,false)!=null)
            throw new AssertionError("OCP snapshot conversion");
        if(!AlertRules.water(SurvivalHud.Reading.from(6,20,false),6)
           || AlertRules.water(SurvivalHud.Reading.from(7,20,false),6)
           || !AlertRules.water(SurvivalHud.Reading.from(12,40,false),6)
           || AlertRules.water(SurvivalHud.Reading.from(0,20,false),0)
           || AlertRules.water(null,6) || !AlertRules.continuous(13))
            throw new AssertionError("water threshold");
        if(!SurvivalHud.replaces("ocphud","status_bars") || !SurvivalHud.replaces("ocpsurvival","water_bar")
           || !SurvivalHud.replaces("ocpsurvival","sanity_bar") || !SurvivalHud.replaces("ocpsan","sanity_bar")
           || SurvivalHud.replaces("ocpsurvival","ocpsan_hallucination") || SurvivalHud.replaces("ocphud","other")
           || SurvivalHud.replaces("other","status_bars"))
            throw new AssertionError("overlay scope");
        System.out.println("OCP 0.1.2 reading scales, warnings and overlay selection verified");
        String[] meds={"superbwarfare:medical_kit","survival_instinct:adrenaline_injector",
            "survival_instinct:blood_syringe","survival_instinct:medkit_bag","minecraft:golden_apple"};
        for(String id:meds){
            var key=net.minecraft.resources.ResourceLocation.parse(id);
            if(!Supplies.medical(key) || Supplies.conventionalThrowable(key))throw new AssertionError(id);
        }
        for(String path:new String[]{"hand_grenade","rgo_grenade","m18_smoke_grenade","c4_bomb","claymore_mine","blu_43_mine","tm_62"})
            if(!Supplies.conventionalThrowable(net.minecraft.resources.ResourceLocation.parse("superbwarfare:"+path)))throw new AssertionError(path);
        for(String path:new String[]{"grenade_40mm","ptkm_1r","mortar_shell_smoke","lunge_mine","edd","armor_plate"})
            if(Supplies.conventionalThrowable(net.minecraft.resources.ResourceLocation.parse("superbwarfare:"+path)))throw new AssertionError(path);
        if(Supplies.spare(net.minecraft.resources.ResourceLocation.parse("gwo:armor_plate")) ||
          !Supplies.spare(net.minecraft.resources.ResourceLocation.parse("superbwarfare:armor_plate")))throw new AssertionError("spares");
        for(String id:new String[]{"lrtactical:m67","lrtactical:rgn","lrtactical:smoke_grenade","lrtactical:flash_grenade",
            "lrtactical:molotov","lrtactical:c4","emx_re:emx_mgl"})
            if(!Supplies.validThrowable(id))throw new AssertionError(id);
        for(String invalid:new String[]{"","lrtactical:empty","bad name"})
            if(Supplies.validThrowable(invalid))throw new AssertionError("bad id");
        for(int capacity:new int[]{15,30,45,72}){
            var plate=new WarfarePlates(null,capacity/2f,capacity,false);
            if(plate.segment(plate.points(),0)!=1 || plate.segment(plate.points(),1)!=.5f ||
                plate.segment(plate.points(),2)!=0 || plate.segment(capacity,2)!=1)throw new AssertionError("segments");
        }
        var nameTest=net.minecraft.network.chat.Component.literal("§3Extra Awaken ")
            .append(net.minecraft.network.chat.Component.literal("尖兵").withStyle(st->st.withColor(0xf53a45)));
        var styled=InspectTitle.styled(nameTest,net.minecraft.network.chat.Style.EMPTY);
        var colors=new java.util.ArrayList<Integer>();
        net.minecraft.util.StringDecomposer.iterateFormatted(styled,net.minecraft.network.chat.Style.EMPTY,
            (ix,style,cp)->colors.add(style.getColor().getValue()));
        if(!styled.getString().equals("Extra Awaken 尖兵") || colors.get(0)!=0x00aaaa ||
            colors.get(colors.size()-1)!=0xf53a45)throw new AssertionError("inspection colours "+colors);
        System.out.println("Verified formatted titles, medical items, throwable types and plate capacities");
        int runs=0;
        for(int w:new int[]{320,360,427,480,640,720,960,1280,1440,1920,2560,3840})
        for(float aspect:new float[]{1.33f,1.6f,1.778f,2.33f,3.55f})
        for(int size:new int[]{65,80,100,115,135})
        for(boolean center:new boolean[]{true,false}){
            int h=Math.max(240,Math.round(w/aspect));
            float scale=Hotbar.scale(w,h,size);
            float x=Hotbar.left(w,scale)-27*scale;
            float y=Hotbar.position(h,scale,center?-h/3:0);
            if(x<0 || y-3*scale<0 || y+24*scale>h || x+243*scale>w)throw new AssertionError("hotbar outside "+w+"x"+h);
            runs++;
        }
        if(Hotbar.ITEM*2+16!=Hotbar.CELL)throw new AssertionError("unaligned item");
        java.util.function.ToIntFunction<String> width=v->v.codePoints().map(n->n<128?6:9).sum();
        for(String raw:new String[]{"§3Extra Awaken “尖兵”","§eM4A1","§a试验步枪・远距离特种作战改进型长枪 M-16A4","🛰".repeat(150)}){
            String name=NameFit.clean(raw);
            var lines=NameFit.layout(name,165,20f/7,16f/7,width);
            if(lines.first().contains("§") || lines.scale()<16f/7-.001f ||
               lines.scale()*Math.max(width.applyAsInt(lines.first()),width.applyAsInt(lines.second()))>165.001f)
                throw new AssertionError("name overflow "+lines);
            if(name.contains("尖兵") && (!lines.second().contains("尖兵")||lines.second().contains("…")))throw new AssertionError(lines);
        }
        if(AlertRules.sanity(-1,30)||AlertRules.sanity(.31f,30)||!AlertRules.sanity(.30f,30)||AlertRules.sanity(0,0)
           ||AlertRules.food(0,0)||AlertRules.food(7,6)||!AlertRules.food(6,6))throw new AssertionError("alert thresholds");
        if(AlertRules.bullets(Words.AUTO)!=5 || AlertRules.bullets(Words.lookup("semi"))!=1 || AlertRules.bullets(Words.BURST)!=3)
            throw new AssertionError("fire mode");
        System.out.println("Name widths, thresholds, fire modes and centering verified");
        if(!Words.AUTO.get().equals("全自动") || !HudLayout.compass())throw new AssertionError("defaults");
        CoreSettings.Key.CHINESE.set(0); HudLayout.translate("LOW",true);
        if(!Words.LOW.get().equals("弹量不足") || !Words.AUTO.get().equals("AUTO"))throw new AssertionError("local override");
        HudLayout.translate("LOW",null);
        if(!Words.LOW.get().equals(Words.LOW.en))throw new AssertionError("reset entry");
        for(Words label:Words.values())if(label.zh.isBlank() || label.en.isBlank())throw new AssertionError(label);
        CoreSettings.Key.COMPASS.set(0);
        if(HudLayout.compass())throw new AssertionError("compass off");
        System.out.println("Language switching and "+Words.values().length+" bilingual entries verified");
        DamageBurst hits=new DamageBurst();
        hits.hit(100,5000,33,10);
        hits.hit(100,5000,17,12.46f);
        if(hits.shownTotal!=50 || hits.shownDamage!=17 || hits.dps(100)!=50
                || Math.abs(hits.shownDistance-12.46)>.001)throw new AssertionError("same frame");
        hits.hit(850,5000,5,14);
        hits.hit(950,5000,Float.NaN,14);
        hits.hit(950,5000,-1,14);
        hits.advance(1099);
        if(hits.shownTotal!=55 || hits.shownDamage!=5 || hits.dps(1099)!=55 ||
            hits.dps(1100)!=5 || hits.dps(1850)!=0)throw new AssertionError("DPS window");
        hits.hit(5850,5000,0.25f,0);
        if(hits.shownTotal!=.25 || hits.dps(5850)!=.25 || !"0.3".equals(DamageMeter.number(.25)))
            throw new AssertionError("new burst");
        if(hits.advance(11150) || hits.shownTotal!=0)throw new AssertionError("expiry");
        for(int value:new int[]{7,17,999,1000,9999,10000,12345,99999,100000,123456,1000000}){
            hits.clear();
            hits.hit(100,5000,value-1,10);
            hits.hit(110,5000,1,10);
            String total=DamageMeter.number(hits.shownTotal);
            String padded=DamageMeter.leadingZeros(total,DamageMeter.TOTAL_DIGITS)+total;
            if(!padded.equals(String.format(java.util.Locale.ROOT,"%05d",value))
                    || hits.shownDamage!=1 || hits.dps(110)!=value)throw new AssertionError("total "+padded);
            hits.hit(120,5000,value,10);
            String last=DamageMeter.number(hits.shownDamage);
            String recent=DamageMeter.leadingZeros(last,DamageMeter.HIT_DIGITS)+last;
            if(!recent.equals(String.format(java.util.Locale.ROOT,"%03d",value))
                    || hits.shownTotal!=2*value)throw new AssertionError("latest "+recent);
        }
        if(!DamageMeter.leadingZeros(DamageMeter.number(.25),5).isEmpty()
          || !DamageMeter.leadingZeros(DamageMeter.number(.01),5).isEmpty()
          || !DamageMeter.number(1e20).equals("100000000000000000000"))
            throw new AssertionError("fractional or large hit");
        System.out.println("Damage totals and latest hits verified across 999, 9999, 99999 and 1000000");
        var red=CoreSettings.Key.DAMAGE_RED_AT;
        if(red.value()!=1000 || !red.display().equals("1000 点") || red.position()!=.5)
            throw new AssertionError("default full red threshold");
        if(DamageBurst.totalColor(500,1000)!=0xff8080 || DamageBurst.totalColor(999.9,1000)==0xff0000)
            throw new AssertionError("half progress or premature red");
        for(int limit:new int[]{1,25,100,500,1000,10000,100000}){
            red.set(limit);
            int previous=0xffffff;
            for(int damage=0;damage<=limit+5;damage++){
                int ink=DamageBurst.totalColor(damage,red.value());
                if(ink>>16!=255 || ink>previous || (damage==0 && ink!=0xffffff) ||
                   (damage>=limit)!=(ink==0xff0000))throw new AssertionError("full red at "+limit+" / "+damage);
                previous=ink;
            }
        }
        int prior=0;
        for(int tick=0;tick<=112;tick++){
            red.slide(tick/112.0);
            if(red.value()<prior || Math.abs(red.position()-tick/112.0)>.01)throw new AssertionError("slider "+tick);
            prior=red.value();
        }
        if(red.value()!=100000)throw new AssertionError("upper end");
        red.slide(0);
        if(red.value()!=1)throw new AssertionError("lower end");
        red.slide(.5);
        if(red.value()!=1000)throw new AssertionError("default");
        red.set(2741);
        String saved=HudLayout.snapshot();
        red.set(1000);
        HudLayout.restore(saved);
        if(red.value()!=2741)throw new AssertionError("saved threshold");
        red.set(red.initial);
        System.out.println("Full red threshold, colour saturation, slider positions and persistence verified");
        System.out.println("Same-frame hit, instant last, progressive red, reset and rolling DPS verified");
        for(int interval:new int[]{4,8,10,16,20,25,40,50,80}){
            Motion m=new Motion();
            m.step(100,179,0,1);m.target=true;
            for(int t=interval;t<640;t+=interval){
                float before=m.amount;
                m.step(100+t,-179,0,1);
                if(m.amount<before || m.amount>1 || Math.abs(m.dx)>1)throw new AssertionError("advance");
                if(t==200 && Math.abs(m.amount-.89262)>.001)throw new AssertionError("frame dependence");
            }
            if(m.amount!=1)throw new AssertionError("on");
            m.target=false;
            for(int i=0;i<4;i++)m.step(m.last+interval,-179,0,0);
            float before=m.amount;
            m.target=true;
            m.step(m.last+1,-179,0,0);
            if(Math.abs(m.amount-before)>.008)throw new AssertionError("reversal jump");
            m.target=false;
            for(int t=0;t<=800;t+=interval)m.step(m.last+interval,0,0,0);
            if(m.amount!=0)throw new AssertionError("off");
            if(m.chatOpacity(1050,true)!=0 || m.chatOpacity(1350,false)!=0 ||
                m.chatOpacity(1430,false)!=.5f || m.chatOpacity(1510,false)!=1)throw new AssertionError("chat");
        }
        System.out.println(runs+" hotbar sizes verified, switch cadence, reversals and chat passed");
    }
}
