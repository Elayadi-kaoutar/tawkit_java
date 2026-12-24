package com.mosquee.ui.admin;

import com.mosquee.model.City;
import java.util.List;
import java.util.Map;

/** Mosquees connues proposees apres le choix d'une ville. */
public final class MosquePresets {

    private MosquePresets() {
    }

    private static final Map<String, List<MosquePreset>> MOSQUE_PRESETS = Map.ofEntries(
            Map.entry("al hoceima", List.of(
                    new MosquePreset("Mosquee Al-Nour (Centre-ville)", 35.2472, -3.9322),
                    new MosquePreset("Grande Mosquee Mohammed VI", 35.2415, -3.9389),
                    new MosquePreset("Mosquee Bades", 35.2498, -3.9285),
                    new MosquePreset("Mosquee Calabonita", 35.2418, -3.9225))),
            Map.entry("tanger", List.of(
                    new MosquePreset("Grande Mosquee de Tanger (Medina)", 35.7865, -5.8105),
                    new MosquePreset("Mosquee Mohammed V", 35.7768, -5.8037),
                    new MosquePreset("Mosquee Syrienne (Iberia)", 35.7789, -5.8165))),
            Map.entry("tetouan", List.of(
                    new MosquePreset("Grande Mosquee de Tetouan", 35.5714, -5.3626),
                    new MosquePreset("Mosquee Hassan II", 35.5738, -5.3689),
                    new MosquePreset("Mosquee Al-Oumma", 35.5782, -5.3594))),
            Map.entry("nador", List.of(
                    new MosquePreset("Grande Mosquee Mohammed V", 35.1688, -2.9276),
                    new MosquePreset("Mosquee Al-Fath", 35.1742, -2.9331))),
            Map.entry("oujda", List.of(
                    new MosquePreset("Grande Mosquee d'Oujda", 34.6778, -1.9114),
                    new MosquePreset("Mosquee Mohammed VI", 34.6685, -1.9068))),
            Map.entry("fes", List.of(
                    new MosquePreset("Mosquee Al Quaraouiyine", 34.0649, -4.9733),
                    new MosquePreset("Mosquee Al-Andalous", 34.0617, -4.9686),
                    new MosquePreset("Mosquee R'cif", 34.0628, -4.9756))),
            Map.entry("meknes", List.of(
                    new MosquePreset("Grande Mosquee de Meknes", 33.8951, -5.5653),
                    new MosquePreset("Mosquee Roua", 33.8894, -5.5612))),
            Map.entry("rabat", List.of(
                    new MosquePreset("Mosquee Hassan", 34.0241, -6.8228),
                    new MosquePreset("Mosquee Assounna", 34.0119, -6.8358),
                    new MosquePreset("Mosquee Al-Fath (Agdal)", 34.0012, -6.8489))),
            Map.entry("casablanca", List.of(
                    new MosquePreset("Mosquee Hassan II", 33.6085, -7.6327),
                    new MosquePreset("Mosquee Al Qods (Roches Noires)", 33.5912, -7.5904),
                    new MosquePreset("Mosquee Saoudienne (Ain Diab)", 33.5964, -7.6689))),
            Map.entry("marrakech", List.of(
                    new MosquePreset("Mosquee Koutoubia", 31.6241, -7.9936),
                    new MosquePreset("Mosquee Ben Youssef", 31.6322, -7.9867),
                    new MosquePreset("Mosquee Moulay El Yazid (Kasbah)", 31.6175, -7.9889))),
            Map.entry("agadir", List.of(
                    new MosquePreset("Mosquee Mohammed V (Talborjt)", 30.4258, -9.5931),
                    new MosquePreset("Mosquee Loubnane", 30.4214, -9.5982))),
            Map.entry("laayoune", List.of(
                    new MosquePreset("Grande Mosquee Moulay Abdelaziz", 27.1536, -13.1994))),
            Map.entry("paris", List.of(
                    new MosquePreset("Grande Mosquee de Paris", 48.8421, 2.3551))),
            Map.entry("makkah", List.of(
                    new MosquePreset("Al-Masjid Al-Haram", 21.4225, 39.8262))));

    public static List<MosquePreset> forCity(City city) {
        return MOSQUE_PRESETS.getOrDefault(normalizeCityKey(city.nameFr()),
                MOSQUE_PRESETS.getOrDefault(normalizeCityKey(city.nameEn()), List.of()));
    }

    private static String normalizeCityKey(String name) {
        if (name == null) {
            return "";
        }
        return java.text.Normalizer.normalize(name.trim().toLowerCase(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}
