// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.util.Locale;

/** Localise fixed HUD text only. Player, item and key names come from the game. */
enum Words {
    AUTO("AUTO","全自动"), SEMI("SEMI","半自动"), BURST("BURST","爆发射击"),
    AMMO("AMMO","弹药"), CAP("CAP","容量"), FULL("HIGH AMMUNITION","弹量充足"),
    LOW("LOW AMMUNITION","弹量不足"), RELOADING("RELOADING","正在换弹"),
    DIRECT("INVENTORY FEED","背包供弹"), HEAT("HEAT","热量"), HOT("OVERHEATED","枪管过热"),
    JAM("WEAPON JAMMED","枪械卡壳"), NORMAL("NORMAL","常规据枪"), CANTED("CANTED","斜置据枪"), LOCKED("LOCKED","已锁定"),
    SHIELD_ON("SHIELD SYSTEM ONLINE","防护在线"), SHIELD_OFF("SHIELD SYSTEM OFFLINE","防护失效"),
    LIFE("LIFE SUPPORT SYSTEM ONLINE","生命维持系统在线"), BLOOD("WARNING: SEVERE BLOOD LOSS","警告 · 严重失血"),
    TRAUMA("SERIOUS TRAUMA DETECTED","伤势危重"), TOXIN("NEUROTOXIN DETECTED","毒素侵袭"),
    BURN("EXTREME HEAT DETECTED","高温灼伤"), BLAST("BLAST IMPACT DETECTED","爆炸冲击"),
    OXYGEN("OXYGEN CRITICAL","氧气告急"), BROKEN("ARMOR PLATE DEPLETED","防弹插板耗尽"),
    ACID("CORROSION DETECTED","腐蚀侵袭"), RADIATION("RADIATION EXPOSURE","辐射暴露"),
    UNSTABLE("LOW SANITY","理智过低"), HUNGRY("LOW FOOD","饱食度过低"),
    WATER("H2O","水分"), FATIGUE("FATIGUE","疲劳"), THIRST("LOW WATER","水分过低"),
    LEVEL("Lv.","等级 "), FOOD("FOOD","饱食"), SAN("SAN","理智"), INS("INS","灵感"),
    STA("STA","体力"), FRONT("F","前板"), BACK("B","后板"), AP("AP","防弹插板"),
    PLATE("PLATE","备用板"), AIR("O2","氧气"),
    EMPTY("EMPTY","空槽"), HOTBAR("HOTBAR","快捷栏"), SLOT("SLOT","槽位"),
    GEAR("GEAR","装备"), DUR("DUR","耐久"), BLOCK("BLOCK","方块"), ITEM("ITEM","物品"),
    STACK("STACK","数量"), PREVIEW("CORE RISE / PREVIEW","装备预览"),
    METER("M E T E R","米"), HIT("L A S T     D A M A G E     /     P E R     R O U N D","本次伤害"),
    TOTAL("T O T A L     D A M A G E","累计伤害"), HISTORY("PICKUP","拾取记录"),
    TALK("SPEAKING","正在发言"), WHISPER("WHISPER","低语"), OFF("VOICE OFF","语音关闭"),
    DISCONNECTED("OFFLINE","语音离线"), MUTE("MUTED","麦克风静音"), ONLINE("ONLINE","语音在线"),
    NORTH("N","北"), NE("NE","东北"), EAST("E","东"), SE("SE","东南"),
    SOUTH("S","南"), SW("SW","西南"), WEST("W","西"), NW("NW","西北"),
    RIFLE("RIFLE","步枪"), SNIPER("SNIPER","狙击步枪"), MG("MG","机枪"), LMG("LMG","轻机枪"),
    SMG("SMG","冲锋枪"), SHOTGUN("SHOTGUN","霰弹枪"), PISTOL("PISTOL","手枪"),
    RPG("RPG","火箭筒"), LAUNCHER("LAUNCHER","发射器"), DMR("DMR","精确射手步枪"),
    SCOPE("SCOPE","瞄准镜"), GRIP("GRIP","握把"), STOCK("STOCK","枪托"), MUZZLE("MUZZLE","枪口"),
    LASER("LASER","激光指示器"), EXTENDED_MAG("EXTENDED MAG","扩容弹匣"), AMMO_MOD("AMMO MOD","弹药改装"),
    MAGAZINE("MAGAZINE","弹匣"), BARREL("BARREL","枪管"), HANDGUARD("HANDGUARD","护木"),
    SIGHT("SIGHT","瞄具"), TACTICAL("TACTICAL","战术配件"), ADAPTER("ADAPTER","转接座");

    final String en,zh;
    Words(String en,String zh){this.en=en;this.zh=zh;}
    String get(){return HudLayout.chinese(name())?zh:en;}
    static Words lookup(String key){
        if(key==null || key.isBlank())return null;
        String id=key.strip().replace(' ','_').toUpperCase(Locale.ROOT);
        return switch(id){
            case "AUTOMATIC","FULL_AUTO","FULLAUTO" -> AUTO;
            case "SINGLE","SEMI_AUTO","SEMIAUTO","SEMI_AUTOMATIC" -> SEMI;
            case "BURST_FIRE","BURST_3","THREE_ROUND_BURST" -> BURST;
            default -> BY_ID.get(id);
        };
    }
    private static final java.util.Map<String,Words> BY_ID=new java.util.HashMap<>();
    static {for(Words w:values())BY_ID.put(w.name(),w);}
    static String resolve(String key){
        Words word=lookup(key);
        return word==null?key:word.get();
    }
}
