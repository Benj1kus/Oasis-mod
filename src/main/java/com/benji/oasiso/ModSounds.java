package com.benji.oasiso;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Oasiso.MODID);

    public static final RegistryObject<SoundEvent> MAGNETIC = registerSoundEvent("magnetic");
    public static final RegistryObject<SoundEvent> HONK = registerSoundEvent("honk");
    public static final RegistryObject<SoundEvent> TOWER_PLACE = registerSoundEvent("tower_place");
    public static final RegistryObject<SoundEvent> CAST = registerSoundEvent("cast");

    public static final RegistryObject<SoundEvent> KR_WATER_LOOP = registerSoundEvent("kr_water_loop");
    public static final RegistryObject<SoundEvent> KR_WATER_LOOP_UNDER = registerSoundEvent("kr_water_loop_under");

    public static final RegistryObject<SoundEvent> ENTROPY_WATER_LOOP = registerSoundEvent("entropy_water_loop");
    public static final RegistryObject<SoundEvent> ENTROPY_WATER_LOOP_UNDER = registerSoundEvent("entropy_water_loop_under");

    public static final RegistryObject<SoundEvent> HEAL = registerSoundEvent("heal");

    //CUSTOM INNER VOICES
    public static final RegistryObject<SoundEvent> BEAST = registerSoundEvent("beast");
    public static final RegistryObject<SoundEvent> SPRINGV = registerSoundEvent("springv");
    public static final RegistryObject<SoundEvent> GRANDPA = registerSoundEvent("grandpa");
    public static final RegistryObject<SoundEvent> EHH = registerSoundEvent("ehh");
    public static final RegistryObject<SoundEvent> MECHANICAL = registerSoundEvent("mechanical");
    public static final RegistryObject<SoundEvent> TUN = registerSoundEvent("tun");
    public static final RegistryObject<SoundEvent> BOB = registerSoundEvent("bob");
    public static final RegistryObject<SoundEvent> SOUL_ANGRY = registerSoundEvent("soul_angry");
    public static final RegistryObject<SoundEvent> SOUL_KID = registerSoundEvent("soul_kid");
    public static final RegistryObject<SoundEvent> SOUL_SAD = registerSoundEvent("soul_sad");
    public static final RegistryObject<SoundEvent> BONG = registerSoundEvent("bong");

    public static final RegistryObject<SoundEvent> LILY_JUMP = registerSoundEvent("lily_jump");

    public static final RegistryObject<SoundEvent> FIGHT = registerSoundEvent("fight");
    public static final RegistryObject<SoundEvent> APOLLYON_THEME = registerSoundEvent("apollyon_theme");
    public static final RegistryObject<SoundEvent> CUTSCENE_THEME = registerSoundEvent("cutscene_theme");
    public static final RegistryObject<SoundEvent> SOUL_AMBIENT = registerSoundEvent("soul_ambient");

    public static final RegistryObject<SoundEvent> SOUL_CRACK1 = registerSoundEvent("soul_crack1");
    public static final RegistryObject<SoundEvent> SOUL_CRACK2 = registerSoundEvent("soul_crack2");
    public static final RegistryObject<SoundEvent> SOUL_CRACK3 = registerSoundEvent("soul_crack3");

    public static final RegistryObject<SoundEvent> FLUWIRUS_BOP = registerSoundEvent("fluwirus_bop");
    public static final RegistryObject<SoundEvent> FLUWIRUS_CLEAN = registerSoundEvent("fluwirus_clean");

    public static final RegistryObject<SoundEvent> SOUL_IMPACT = registerSoundEvent("soul_impact");

    public static final RegistryObject<SoundEvent> WELL_IDLE = registerSoundEvent("well_idle");
    public static final RegistryObject<SoundEvent> WELL_PUNCH = registerSoundEvent("well_punch");
    public static final RegistryObject<SoundEvent> ENTROPY_EXPLODE = registerSoundEvent("entropy_explode");
    public static final RegistryObject<SoundEvent> WARNING = registerSoundEvent("warning");
    public static final RegistryObject<SoundEvent> SCIENCE_TXT = registerSoundEvent("science_txt");
    public static final RegistryObject<SoundEvent> STORE_THEME = registerSoundEvent("store_theme");

    public static final RegistryObject<SoundEvent> HAPPY_TXT = registerSoundEvent("happy_txt");
    public static final RegistryObject<SoundEvent> SAD_TXT = registerSoundEvent("sad_txt");
    public static final RegistryObject<SoundEvent> ANGER_TXT = registerSoundEvent("anger_txt");

    public static final RegistryObject<SoundEvent> PALADIN_VOICE = registerSoundEvent("paladin_voice");
    public static final RegistryObject<SoundEvent> OSIRIS_VOICE = registerSoundEvent("osiris_voice");

    public static final RegistryObject<SoundEvent> GLOV_BOUNCE = registerSoundEvent("glov_bounce");

    public static final RegistryObject<SoundEvent> BEAM_LOOP = registerSoundEvent("beam_loop");

    public static final RegistryObject<SoundEvent> CREATURE_IDLE1 = registerSoundEvent("creature_idle1");
    public static final RegistryObject<SoundEvent> CREATURE_IDLE2 = registerSoundEvent("creature_idle2");
    public static final RegistryObject<SoundEvent> CREATURE_HIT = registerSoundEvent("creature_hit");
    public static final RegistryObject<SoundEvent> CREATURE_DEATH = registerSoundEvent("creature_death");
    public static final RegistryObject<SoundEvent> CREATURE_SPAWN = registerSoundEvent("creature_spawn");

    public static final RegistryObject<SoundEvent> ENTROPY_DEATH = registerSoundEvent("entropy_death");

    public static final RegistryObject<SoundEvent> SAD_IDLE1 = registerSoundEvent("sad_idle1");
    public static final RegistryObject<SoundEvent> SAD_IDLE2 = registerSoundEvent("sad_idle2");
    public static final RegistryObject<SoundEvent> SAD_IDLE3 = registerSoundEvent("sad_idle3");
    public static final RegistryObject<SoundEvent> SAD_HURT = registerSoundEvent("sad_hurt");
    public static final RegistryObject<SoundEvent> SAD_CAST = registerSoundEvent("sad_cast");
    public static final RegistryObject<SoundEvent> SAD_STUN = registerSoundEvent("sad_stun");

    public static final RegistryObject<SoundEvent> AZAVIL_IDLE1 = registerSoundEvent("azavil_idle1");
    public static final RegistryObject<SoundEvent> AZAVIL_IDLE2 = registerSoundEvent("azavil_idle2");
    public static final RegistryObject<SoundEvent> AZAVIL_HURT = registerSoundEvent("azavil_hurt");
    public static final RegistryObject<SoundEvent> AZAVIL_STEP = registerSoundEvent("azavil_step");
    public static final RegistryObject<SoundEvent> AZAVIL_DEATH = registerSoundEvent("azavil_death");

    public static final RegistryObject<SoundEvent> AZAVIL_WAR_IDLE1 = registerSoundEvent("azavil_war_idle1");
    public static final RegistryObject<SoundEvent> AZAVIL_WAR_IDLE2 = registerSoundEvent("azavil_war_idle2");
    public static final RegistryObject<SoundEvent> AZAVIL_WAR_HURT = registerSoundEvent("azavil_war_hurt");
    public static final RegistryObject<SoundEvent> AZAVIL_WAR_STEP = registerSoundEvent("azavil_war_step");
    public static final RegistryObject<SoundEvent> AZAVIL_WAR_DEATH = registerSoundEvent("azavil_war_death");

    public static final RegistryObject<SoundEvent> TALK = registerSoundEvent("talk");


    public static final RegistryObject<SoundEvent> ANGER_IDLE1 = registerSoundEvent("anger_idle1");
    public static final RegistryObject<SoundEvent> ANGER_IDLE2 = registerSoundEvent("anger_idle2");
    public static final RegistryObject<SoundEvent> ANGER_IDLE3 = registerSoundEvent("anger_idle3");
    public static final RegistryObject<SoundEvent> ANGER_HURT = registerSoundEvent("anger_hurt");
    public static final RegistryObject<SoundEvent> ANGER_ATTACK = registerSoundEvent("anger_attack");
    public static final RegistryObject<SoundEvent> ANGER_SHOCK = registerSoundEvent("anger_shock");

    public static final RegistryObject<SoundEvent> HAPPY_IDLE1 = registerSoundEvent("happy_idle1");
    public static final RegistryObject<SoundEvent> HAPPY_IDLE2 = registerSoundEvent("happy_idle2");
    public static final RegistryObject<SoundEvent> HAPPY_IDLE3 = registerSoundEvent("happy_idle3");
    public static final RegistryObject<SoundEvent> HAPPY_HURT = registerSoundEvent("happy_hurt");
    public static final RegistryObject<SoundEvent> HAPPY_CAST = registerSoundEvent("happy_cast");
    public static final RegistryObject<SoundEvent> KNIFE_HIT = registerSoundEvent("knife_hit");

    public static final RegistryObject<SoundEvent> SOUL_DIE = registerSoundEvent("soul_die");

    public static final RegistryObject<SoundEvent> SPRING1 = registerSoundEvent("spring1");
    public static final RegistryObject<SoundEvent> SPRING2 = registerSoundEvent("spring2");
    public static final RegistryObject<SoundEvent> SPRING3 = registerSoundEvent("spring3");

    public static final RegistryObject<SoundEvent> SCIENCE_IDLE1 = registerSoundEvent("science_idle1");
    public static final RegistryObject<SoundEvent> SCIENCE_IDLE2 = registerSoundEvent("science_idle2");
    public static final RegistryObject<SoundEvent> SCIENCE_IDLE3 = registerSoundEvent("science_idle3");
    public static final RegistryObject<SoundEvent> SCIENCE_HURT = registerSoundEvent("science_hurt");
    public static final RegistryObject<SoundEvent> SCIENCE_DEATH = registerSoundEvent("science_death");

    public static final RegistryObject<SoundEvent> SCARABQ_IDLE1 = registerSoundEvent("scarabq_idle1");
    public static final RegistryObject<SoundEvent> SCARABQ_IDLE2 = registerSoundEvent("scarabq_idle2");
    public static final RegistryObject<SoundEvent> SCARABQ_IDLE3 = registerSoundEvent("scarabq_idle3");
    public static final RegistryObject<SoundEvent> SCARABQ_HURT = registerSoundEvent("scarabq_hurt");
    public static final RegistryObject<SoundEvent> SCARABQ_DEATH = registerSoundEvent("scarabq_death");
    public static final RegistryObject<SoundEvent> SCARABQ_STEP = registerSoundEvent("scarabq_step");
    public static final RegistryObject<SoundEvent> SCARABQ_QTE1 = registerSoundEvent("scarabq_qte1");
    public static final RegistryObject<SoundEvent> SCARABQ_QTE2 = registerSoundEvent("scarabq_qte2");
    public static final RegistryObject<SoundEvent> SCARABQ_DAMAGE1 = registerSoundEvent("scarabq_damage1");
    public static final RegistryObject<SoundEvent> SCARABQ_DAMAGE2 = registerSoundEvent("scarabq_damage2");
    public static final RegistryObject<SoundEvent> SCARABQ_FLARE = registerSoundEvent("scarabq_flare");
    public static final RegistryObject<SoundEvent> SCARABQ_INTRO = registerSoundEvent("scarabq_intro");
    public static final RegistryObject<SoundEvent> SCARABQ_SHOT = registerSoundEvent("scarabq_shot");
    public static final RegistryObject<SoundEvent> SCARABQ_RADIUS = registerSoundEvent("scarabq_radius");
    public static final RegistryObject<SoundEvent> SCARABQ_THEME = registerSoundEvent("scarabq_theme");

    public static final RegistryObject<SoundEvent> SOUL_IDLE1 = registerSoundEvent("soul_idle1");
    public static final RegistryObject<SoundEvent> SOUL_IDLE2 = registerSoundEvent("soul_idle2");
    public static final RegistryObject<SoundEvent> SOUL_IDLE3 = registerSoundEvent("soul_idle3");
    public static final RegistryObject<SoundEvent> SOUL_HURT = registerSoundEvent("soul_hurt");
    public static final RegistryObject<SoundEvent> SOUL_DEATH = registerSoundEvent("soul_death");
    public static final RegistryObject<SoundEvent> SOUL_VOICE = registerSoundEvent("soul_voice");
    public static final RegistryObject<SoundEvent> GSOUL_VOICE = registerSoundEvent("gsoul_voice");

    public static final RegistryObject<SoundEvent> GIVER_IDLE1 = registerSoundEvent("giver_idle1");
    public static final RegistryObject<SoundEvent> GIVER_IDLE2 = registerSoundEvent("giver_idle2");
    public static final RegistryObject<SoundEvent> GIVER_IDLE3 = registerSoundEvent("giver_idle3");
    public static final RegistryObject<SoundEvent> GIVER_HURT = registerSoundEvent("giver_hurt");
    public static final RegistryObject<SoundEvent> GIVER_DEATH = registerSoundEvent("giver_death");

    public static final RegistryObject<SoundEvent> QUI_IDLE1 = registerSoundEvent("qui_idle1");
    public static final RegistryObject<SoundEvent> QUI_IDLE2 = registerSoundEvent("qui_idle2");
    public static final RegistryObject<SoundEvent> QUI_IDLE3 = registerSoundEvent("qui_idle3");
    public static final RegistryObject<SoundEvent> QUI_HURT = registerSoundEvent("qui_hurt");
    public static final RegistryObject<SoundEvent> QUI_DEATH = registerSoundEvent("qui_death");

    public static final RegistryObject<SoundEvent> COWR_IDLE1 = registerSoundEvent("cowr_idle1");
    public static final RegistryObject<SoundEvent> COWR_IDLE2 = registerSoundEvent("cowr_idle2");
    public static final RegistryObject<SoundEvent> COWR_IDLE3 = registerSoundEvent("cowr_idle3");
    public static final RegistryObject<SoundEvent> COWR_HURT = registerSoundEvent("cowr_hurt");
    public static final RegistryObject<SoundEvent> COWR_DEATH = registerSoundEvent("cowr_death");

    public static final RegistryObject<SoundEvent> KWORM_IDLE1 = registerSoundEvent("kworm_idle1");
    public static final RegistryObject<SoundEvent> KWORM_IDLE2 = registerSoundEvent("kworm_idle2");
    public static final RegistryObject<SoundEvent> KWORM_IDLE3 = registerSoundEvent("kworm_idle3");
    public static final RegistryObject<SoundEvent> KWORM_HURT = registerSoundEvent("kworm_hurt");
    public static final RegistryObject<SoundEvent> KWORM_DEATH = registerSoundEvent("kworm_death");
    public static final RegistryObject<SoundEvent> KWORM_DIRT = registerSoundEvent("kworm_dirt");

    public static final RegistryObject<SoundEvent> BCOWR_IDLE1 = registerSoundEvent("bcowr_idle1");
    public static final RegistryObject<SoundEvent> BCOWR_IDLE2 = registerSoundEvent("bcowr_idle2");
    public static final RegistryObject<SoundEvent> BCOWR_IDLE3 = registerSoundEvent("bcowr_idle3");
    public static final RegistryObject<SoundEvent> BCOWR_HURT = registerSoundEvent("bcowr_hurt");
    public static final RegistryObject<SoundEvent> BCOWR_DEATH = registerSoundEvent("bcowr_death");

    public static final RegistryObject<SoundEvent> ESPIDER_IDLE1 = registerSoundEvent("espider_idle1");
    public static final RegistryObject<SoundEvent> ESPIDER_IDLE2 = registerSoundEvent("espider_idle2");
    public static final RegistryObject<SoundEvent> ESPIDER_IDLE3 = registerSoundEvent("espider_idle3");
    public static final RegistryObject<SoundEvent> ESPIDER_HURT = registerSoundEvent("espider_hurt");
    public static final RegistryObject<SoundEvent> ESPIDER_STEP = registerSoundEvent("espider_step");

    public static final RegistryObject<SoundEvent> APOL_IDLE1 = registerSoundEvent("apol_idle1");
    public static final RegistryObject<SoundEvent> APOL_IDLE2 = registerSoundEvent("apol_idle2");
    public static final RegistryObject<SoundEvent> APOL_IDLE3 = registerSoundEvent("apol_idle3");
    public static final RegistryObject<SoundEvent> APOL_HIT = registerSoundEvent("apol_hit");
    public static final RegistryObject<SoundEvent> APOL_SWING = registerSoundEvent("apol_swing");
    public static final RegistryObject<SoundEvent> APOL_HUH = registerSoundEvent("apol_huh");
    public static final RegistryObject<SoundEvent> APOL_SPEAR = registerSoundEvent("apol_spear");
    public static final RegistryObject<SoundEvent> APOL_SUMMON = registerSoundEvent("apol_summon");
    public static final RegistryObject<SoundEvent> APOL_TEL = registerSoundEvent("apol_tel");
    public static final RegistryObject<SoundEvent> APOL_ALERT = registerSoundEvent("apol_alert");
    public static final RegistryObject<SoundEvent> APOL_DRILL = registerSoundEvent("apol_drill");
    public static final RegistryObject<SoundEvent> APOL_BEAM = registerSoundEvent("apol_beam");

    public static final RegistryObject<SoundEvent> BROS_IDLE1 = registerSoundEvent("bros_idle1");
    public static final RegistryObject<SoundEvent> BROS_IDLE2 = registerSoundEvent("bros_idle2");
    public static final RegistryObject<SoundEvent> BROS_IDLE3 = registerSoundEvent("bros_idle3");
    public static final RegistryObject<SoundEvent> BROS_DEAD = registerSoundEvent("bros_dead");
    public static final RegistryObject<SoundEvent> BETEL_SWING1 = registerSoundEvent("betel_swing1");
    public static final RegistryObject<SoundEvent> BETEL_SWING2 = registerSoundEvent("betel_swing2");
    public static final RegistryObject<SoundEvent> BETEL_DASH = registerSoundEvent("betel_dash");
    public static final RegistryObject<SoundEvent> BETEL_TEL = registerSoundEvent("betel_tel");
    public static final RegistryObject<SoundEvent> KETEL_SWING1 = registerSoundEvent("ketel_swing1");
    public static final RegistryObject<SoundEvent> KETEL_SWING2 = registerSoundEvent("ketel_swing2");
    public static final RegistryObject<SoundEvent> KETEL_IMPACT1 = registerSoundEvent("ketel_impact1");
    public static final RegistryObject<SoundEvent> KETEL_IMPACT2 = registerSoundEvent("ketel_impact2");
    public static final RegistryObject<SoundEvent> KETEL_STEP = registerSoundEvent("ketel_step");
    public static final RegistryObject<SoundEvent> KETEL_JUMP = registerSoundEvent("ketel_jump");
    public static final RegistryObject<SoundEvent> BROTHERS_THEME = registerSoundEvent("brothers_theme");
    public static final RegistryObject<SoundEvent> RALSEIA_THEME = registerSoundEvent("ralseia_theme");

    public static final RegistryObject<SoundEvent> EWORM_IDLE1 = registerSoundEvent("eworm_idle1");
    public static final RegistryObject<SoundEvent> EWORM_IDLE2 = registerSoundEvent("eworm_idle2");
    public static final RegistryObject<SoundEvent> EWORM_IDLE3 = registerSoundEvent("eworm_idle3");
    public static final RegistryObject<SoundEvent> EWORM_HURT = registerSoundEvent("eworm_hurt");

    public static final RegistryObject<SoundEvent> TAUNT = registerSoundEvent("taunt");
    public static final RegistryObject<SoundEvent> CHAIN_BUILD = registerSoundEvent("chain_build");
    public static final RegistryObject<SoundEvent> CHAIN_BREAK = registerSoundEvent("chain_break");
    public static final RegistryObject<SoundEvent> CHAIN_COMP = registerSoundEvent("chain_comp");
    public static final RegistryObject<SoundEvent> MARONETTE_THEME = registerSoundEvent("maronette_theme");

    public static final RegistryObject<SoundEvent> SCARAB_IDLE = registerSoundEvent("scarab_idle");
    public static final RegistryObject<SoundEvent> SCARAB_IDLE2 = registerSoundEvent("scarab_idle2");
    public static final RegistryObject<SoundEvent> SCARAB_IDLE3 = registerSoundEvent("scarab_idle3");
    public static final RegistryObject<SoundEvent> SCARAB_DEATH = registerSoundEvent("scarab_death");
    public static final RegistryObject<SoundEvent> SCARAB_STEP = registerSoundEvent("scarab_step");

    public static final RegistryObject<SoundEvent> PALADIN_THEME = registerSoundEvent("paladin_theme");
    public static final RegistryObject<SoundEvent> PALADIN_IDLE1 = registerSoundEvent("paladin_idle1");
    public static final RegistryObject<SoundEvent> PALADIN_IDLE2 = registerSoundEvent("paladin_idle2");
    public static final RegistryObject<SoundEvent> PALADIN_IDLE3 = registerSoundEvent("paladin_idle3");
    public static final RegistryObject<SoundEvent> PALADIN_ATTACK1 = registerSoundEvent("paladin_attack1");
    public static final RegistryObject<SoundEvent> PALADIN_ATTACK2 = registerSoundEvent("paladin_attack2");
    public static final RegistryObject<SoundEvent> PALADIN_DEATH = registerSoundEvent("paladin_death");
    public static final RegistryObject<SoundEvent> PALADIN_SHOCK = registerSoundEvent("paladin_shock");
    public static final RegistryObject<SoundEvent> SWORD_SHIELD = registerSoundEvent("sword_shield");
    public static final RegistryObject<SoundEvent> HEART_KILL = registerSoundEvent("heart_kill");
    public static final RegistryObject<SoundEvent> PALADIN_HURT = registerSoundEvent("paladin_hurt");

    public static final RegistryObject<SoundEvent> MOUTH_USE = registerSoundEvent("mouth_use");
    public static final RegistryObject<SoundEvent> MOUTH_IDLE = registerSoundEvent("mouth_idle");

    public static final RegistryObject<SoundEvent> GASTER = registerSoundEvent("gaster");
    public static final RegistryObject<SoundEvent> SANDSTORM = registerSoundEvent("sandstorm");

    //TURRETMODE
    public static final RegistryObject<SoundEvent> TURRET_MODE_ON = registerSoundEvent("turret_mode_on");
    public static final RegistryObject<SoundEvent> TURRET_MODE_OFF = registerSoundEvent("turret_mode_off");
    public static final RegistryObject<SoundEvent> ON_EA = registerSoundEvent("on_ea");
    public static final RegistryObject<SoundEvent> OFF_EA = registerSoundEvent("off_ea");

    //AZUMAAL

    public static final RegistryObject<SoundEvent> STAGE2_IDLE1 = registerSoundEvent("stage2_idle1");
    public static final RegistryObject<SoundEvent> STAGE2_IDLE2 = registerSoundEvent("stage2_idle2");
    public static final RegistryObject<SoundEvent> STAGE2_IDLE3 = registerSoundEvent("stage2_idle3");
    public static final RegistryObject<SoundEvent> STAGE2_HURT1 = registerSoundEvent("stage2_hurt1");
    public static final RegistryObject<SoundEvent> STAGE2_HURT2 = registerSoundEvent("stage2_hurt2");
    public static final RegistryObject<SoundEvent> STAGE2_HURT3 = registerSoundEvent("stage2_hurt3");

    public static final RegistryObject<SoundEvent> STAGE2_RUN = registerSoundEvent("stage2_run");
    public static final RegistryObject<SoundEvent> STAGE2_POP = registerSoundEvent("stage2_pop");
    public static final RegistryObject<SoundEvent> STAGE2_SCREAM = registerSoundEvent("stage2_scream");
    public static final RegistryObject<SoundEvent> STAGE2_BITE = registerSoundEvent("stage2_bite");

    public static final RegistryObject<SoundEvent> AZUMAAL_IDLE1 = registerSoundEvent("azumaal_idle1");
    public static final RegistryObject<SoundEvent> AZUMAAL_IDLE2 = registerSoundEvent("azumaal_idle2");
    public static final RegistryObject<SoundEvent> AZUMAAL_IDLE3 = registerSoundEvent("azumaal_idle3");
    public static final RegistryObject<SoundEvent> AZUMAAL_HIT = registerSoundEvent("azumaal_hit");
    public static final RegistryObject<SoundEvent> AZUMAAL_DEATH = registerSoundEvent("azumaal_death");
    public static final RegistryObject<SoundEvent> SUMMON_CAST = registerSoundEvent("summon_cast");
    public static final RegistryObject<SoundEvent> EYELID_SHOT = registerSoundEvent("eyelid_shot");
    public static final RegistryObject<SoundEvent> FRAME = registerSoundEvent("frame");
    public static final RegistryObject<SoundEvent> SCISSORS = registerSoundEvent("scissors");
    public static final RegistryObject<SoundEvent> BOMB_SPAWN = registerSoundEvent("bomb_spawn");
    public static final RegistryObject<SoundEvent> TIMER = registerSoundEvent("timer");
    public static final RegistryObject<SoundEvent> EYE_ATTACK = registerSoundEvent("eye_attack");
    public static final RegistryObject<SoundEvent> SWING = registerSoundEvent("swing");
    public static final RegistryObject<SoundEvent> CLONES = registerSoundEvent("clones");
    public static final RegistryObject<SoundEvent> BOSS_SPAWN = registerSoundEvent("boss_spawn");
    public static final RegistryObject<SoundEvent> PORTAL_OPEN = registerSoundEvent("portal_open");
    public static final RegistryObject<SoundEvent> AZUMAAL_SONG = registerSoundEvent("azumaal_song");


    public static final RegistryObject<SoundEvent> EZOMBIE_IDLE1 = registerSoundEvent("ezombie_idle1");
    public static final RegistryObject<SoundEvent> EZOMBIE_IDLE2 = registerSoundEvent("ezombie_idle2");
    public static final RegistryObject<SoundEvent> EZOMBIE_IDLE3 = registerSoundEvent("ezombie_idle3");
    public static final RegistryObject<SoundEvent> EZOMBIE_HURT = registerSoundEvent("ezombie_hurt");
    public static final RegistryObject<SoundEvent> EZOMBIE_DEATH = registerSoundEvent("ezombie_death");

    public static final RegistryObject<SoundEvent> ECREEPER_IDLE1 = registerSoundEvent("ecreeper_idle1");
    public static final RegistryObject<SoundEvent> ECREEPER_IDLE2 = registerSoundEvent("ecreeper_idle2");
    public static final RegistryObject<SoundEvent> ECREEPER_IDLE3 = registerSoundEvent("ecreeper_idle3");
    public static final RegistryObject<SoundEvent> ECREEPER_HURT = registerSoundEvent("ecreeper_hurt");
    public static final RegistryObject<SoundEvent> ECREEPER_DEATH = registerSoundEvent("ecreeper_death");

    public static final RegistryObject<SoundEvent> AZUMAAL_LOOPED = registerSoundEvent("azumaal_looped");


    //DIMENSION
    public static final RegistryObject<SoundEvent> ECHO1 = registerSoundEvent("echo1");
    public static final RegistryObject<SoundEvent> ECHO2 = registerSoundEvent("echo2");
    public static final RegistryObject<SoundEvent> ECHO3 = registerSoundEvent("echo3");

    public static final RegistryObject<SoundEvent> DIMENSION_AMBIENT = registerSoundEvent("dimension_ambient");
    public static final RegistryObject<SoundEvent> GOD_SCREAM = registerSoundEvent("god_scream");
    public static final RegistryObject<SoundEvent> ECHO_STARS = registerSoundEvent("echo_stars");
    public static final RegistryObject<SoundEvent> CHAOS_DEATH = registerSoundEvent("chaos_death");
    public static final RegistryObject<SoundEvent> CHAOS_LIFE = registerSoundEvent("chaos_life");

    //BOMBUL

    public static final RegistryObject<SoundEvent> BOMBUL_HURT = registerSoundEvent("bombul_hurt");
    public static final RegistryObject<SoundEvent> BOMBUL_IDLE = registerSoundEvent("bombul_idle");
    public static final RegistryObject<SoundEvent> SUPPORT = registerSoundEvent("support");

    public static final RegistryObject<SoundEvent> VOICES = registerSoundEvent("voices");
    public static final RegistryObject<SoundEvent> WHITE_FLASH = registerSoundEvent("white_flash");

    public static final RegistryObject<SoundEvent> ENTROPY1 = registerSoundEvent("entropy1");
    public static final RegistryObject<SoundEvent> ENTROPY2 = registerSoundEvent("entropy2");
    public static final RegistryObject<SoundEvent> ENTROPY3 = registerSoundEvent("entropy3");
    public static final RegistryObject<SoundEvent> ENTROPY_PULSE = registerSoundEvent("entropy_pulse");
    public static final RegistryObject<SoundEvent> ENTROPY_LIGHTNING = registerSoundEvent("entropy_lightning");
    public static final RegistryObject<SoundEvent> CRYSTAL_HIT = registerSoundEvent("crystal_hit");


    //caser
    public static final RegistryObject<SoundEvent> CASER1 = registerSoundEvent("caser1");
    public static final RegistryObject<SoundEvent> CASER2 = registerSoundEvent("caser2");
    public static final RegistryObject<SoundEvent> CASER3 = registerSoundEvent("caser3");
    public static final RegistryObject<SoundEvent> CASER_HIT = registerSoundEvent("caser_hit");
    public static final RegistryObject<SoundEvent> CASER_DEFAULT= registerSoundEvent("caser_default");
    public static final RegistryObject<SoundEvent> CASER_SUCCESS= registerSoundEvent("caser_success");
    public static final RegistryObject<SoundEvent> CASER_SPIN= registerSoundEvent("caser_spin");

    //monki
    public static final RegistryObject<SoundEvent> MONKI1 = registerSoundEvent("monki1");
    public static final RegistryObject<SoundEvent> MONKI2 = registerSoundEvent("monki2");
    public static final RegistryObject<SoundEvent> MONKI3 = registerSoundEvent("monki3");
    public static final RegistryObject<SoundEvent> MONKI_HIT = registerSoundEvent("monki_hit");
    public static final RegistryObject<SoundEvent> MONKI_DEATH = registerSoundEvent("monki_death");

    //dasher
    public static final RegistryObject<SoundEvent> DASHER1 = registerSoundEvent("dasher1");
    public static final RegistryObject<SoundEvent> DASHER2 = registerSoundEvent("dasher2");
    public static final RegistryObject<SoundEvent> DASHER3 = registerSoundEvent("dasher3");
    public static final RegistryObject<SoundEvent> DASH = registerSoundEvent("dash");
    public static final RegistryObject<SoundEvent> DASHER_HIT = registerSoundEvent("dasher_hit");
    public static final RegistryObject<SoundEvent> DASHER_ATTACK = registerSoundEvent("dasher_attack");
    public static final RegistryObject<SoundEvent> DASHER_DEATH = registerSoundEvent("dasher_death");

    //titana
    public static final RegistryObject<SoundEvent> TITANA1 = registerSoundEvent("titana1");
    public static final RegistryObject<SoundEvent> TITANA2 = registerSoundEvent("titana2");
    public static final RegistryObject<SoundEvent> TITANA3 = registerSoundEvent("titana3");
    public static final RegistryObject<SoundEvent> TITANA_HIT = registerSoundEvent("titana_hit");
    public static final RegistryObject<SoundEvent> TITANA_STEP = registerSoundEvent("titana_step");
    public static final RegistryObject<SoundEvent> TITANA_ATTACK = registerSoundEvent("titana_attack");
    public static final RegistryObject<SoundEvent> TITANA_DEATH = registerSoundEvent("titana_death");

    //cacto
    public static final RegistryObject<SoundEvent> CACTO1 = registerSoundEvent("cacto1");
    public static final RegistryObject<SoundEvent> CACTO2 = registerSoundEvent("cacto2");
    public static final RegistryObject<SoundEvent> CACTO3 = registerSoundEvent("cacto3");
    public static final RegistryObject<SoundEvent> CACTO_HIT = registerSoundEvent("cacto_hit");
    public static final RegistryObject<SoundEvent> CACTO_DEATH = registerSoundEvent("cacto_death");

    //sandgolem

    public static final RegistryObject<SoundEvent> SANDGOLEM1 = registerSoundEvent("sandgolem1");
    public static final RegistryObject<SoundEvent> SANDGOLEM2 = registerSoundEvent("sandgolem2");
    public static final RegistryObject<SoundEvent> SANDGOLEM3 = registerSoundEvent("sandgolem3");
    public static final RegistryObject<SoundEvent> SANDGOLEM_HIT = registerSoundEvent("sandgolem_hit");
    public static final RegistryObject<SoundEvent> SANDGOLEM_STEP = registerSoundEvent("sandgolem_step");


    public static final RegistryObject<SoundEvent> YES = registerSoundEvent("yes");

    public static final RegistryObject<SoundEvent> FLOWERY1 = registerSoundEvent("flowery1");
    public static final RegistryObject<SoundEvent> FLOWERY2 = registerSoundEvent("flowery2");
    public static final RegistryObject<SoundEvent> FLOWERY3 = registerSoundEvent("flowery3");
    public static final RegistryObject<SoundEvent> FLOWERY4 = registerSoundEvent("flowery4");
    public static final RegistryObject<SoundEvent> FLOWERY5 = registerSoundEvent("flowery5");
    public static final RegistryObject<SoundEvent> FLOWERY6 = registerSoundEvent("flowery6");
    public static final RegistryObject<SoundEvent> FLOWERY7 = registerSoundEvent("flowery7");
    public static final RegistryObject<SoundEvent> FLOWERY8 = registerSoundEvent("flowery8");
    public static final RegistryObject<SoundEvent> FLOWERY9 = registerSoundEvent("flowery9");
    public static final RegistryObject<SoundEvent> FLOWERY10 = registerSoundEvent("flowery10");
    public static final RegistryObject<SoundEvent> FLOWERY11 = registerSoundEvent("flowery11");
    public static final RegistryObject<SoundEvent> FLOWERY12 = registerSoundEvent("flowery12");
    public static final RegistryObject<SoundEvent> FLOWERY13 = registerSoundEvent("flowery13");

    private static RegistryObject<SoundEvent> registerSoundEvent(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, name)));
    }
}
