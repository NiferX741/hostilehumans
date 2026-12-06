package com.niferx.hostilehumans;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.List;

public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.IntValue SPACING;
    public static final ForgeConfigSpec.IntValue SEPARATION;
    public static final ForgeConfigSpec.IntValue MIN_HUMANS;
    public static final ForgeConfigSpec.IntValue MAX_HUMANS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PLAYERS;
    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("maisons");
        SPACING = BUILDER
                .comment("Distance moyenne entre deux maisons, en chunks.")
                .defineInRange("espacement", 20, 8, 160);
        SEPARATION = BUILDER
                .comment("Distance minimale entre deux maisons, en chunks. Doit rester inferieure a l'espacement.")
                .defineInRange("separation", 8, 4, 80);
        MIN_HUMANS = BUILDER
                .comment("Nombre minimum d'humains hostiles dans chaque maison.")
                .defineInRange("humainsMin", 2, 1, 6);
        MAX_HUMANS = BUILDER
                .comment("Nombre maximum d'humains hostiles dans chaque maison.")
                .defineInRange("humainsMax", 4, 1, 6);
        BUILDER.pop();

        BUILDER.push("skins");
        PLAYERS = BUILDER
                .comment("Pseudos Minecraft. Leur skin est telecharge au lancement (minotar.net, puis mc-heads.net) et mis en cache dans config/hostilehumans/skincache. Les joueurs connectes sont aussi ajoutes au tirage. Si un skin ne peut pas etre telecharge, un skin original de secours est utilise. Aucun skin de joueur n'est inclus dans le jar.")
                .defineList("pseudos", Arrays.asList(
                        "Notch", "jeb_", "Dinnerbone", "Grumm", "C418", "Hypixel",
                        "Dream", "GeorgeNotFound", "Sapnap", "Technoblade", "Ph1LzA",
                        "TommyInnit", "Tubbo", "Ranboo", "Grian", "MumboJumbo",
                        "GoodTimesWithScar", "iJevin", "Xisumavoid", "EthosLab",
                        "BdoubleO100", "Docm77", "VintageBeef", "CaptainSparklez",
                        "DanTDM", "LDShadowLady", "Smallishbeans", "fWhip",
                        "GeminiTay", "falsesymmetry", "cubfan135", "ZombieCleo",
                        "PearlescentMoon", "impulseSV", "Tangotek", "Skizzleman",
                        "ibxtoycat", "iskall85", "Stressmonster101", "xBCrafted"
                ), value -> value instanceof String && PlayerSkins.valid((String) value));
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private Config() {}
}
