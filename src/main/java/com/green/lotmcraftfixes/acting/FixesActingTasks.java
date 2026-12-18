package com.green.lotmcraftfixes.acting;

import com.green.lotmcraftfixes.settings.FixSettings;
import de.jakob.lotm.beyonders.acting.ActingTaskRegistry;
import de.jakob.lotm.beyonders.acting.EventActingTask;

/**
 * Acting methods for the Paragon and Hanged Man pathways, which LOTMCraft has none for.
 *
 * Each task is an ordinary LOTMCraft acting task: its id is the acting event that completes it
 * (ability uses are "use_<ability id>", fired by LOTMCraft itself; the rest are fired by
 * FixesActingEvents or by LOTMCraft's own acting events). Amounts and cooldowns follow LOTMCraft's
 * own scale. There are none for Sequence 0, because LOTMCraft scales acting digestion by the
 * sequence number, so a Sequence 0 task would digest nothing (no pathway has any).
 *
 * The whole set for a pathway can be switched off per world (FixSettings.ACTING_PARAGON /
 * ACTING_HANGED_MAN); ActingTaskRegistryMixin then hides these tasks.
 */
public final class FixesActingTasks {
    private FixesActingTasks() {}

    /** One of this mod's acting tasks, remembering which world switch controls it. */
    public static final class Task extends EventActingTask {
        public final String switchId;

        public Task(String id, float amount, long cooldownTicks, String switchId) {
            super(id, amount, cooldownTicks);
            this.switchId = switchId;
        }
    }

    private static void paragon(int sequence, String id, float amount, long cooldown) {
        ActingTaskRegistry.register("paragon", sequence, new Task(id, amount, cooldown, FixSettings.ACTING_PARAGON));
    }

    private static void hangedMan(int sequence, String id, float amount, long cooldown) {
        ActingTaskRegistry.register("hanged_man", sequence, new Task(id, amount, cooldown, FixSettings.ACTING_HANGED_MAN));
    }

    public static void register() {
        // ---- Paragon: knowledge, craftsmanship, civilization
        // 9 Savant: knows and recalls everything; a Great Scientist and Engineer
        paragon(9, "read_written_book", 0.05F, 400L);
        paragon(9, "craft_mechanism", 0.04F, 200L);
        paragon(9, "use_knowledge_paragon_ability", 0.15F, 200L);
        // 8 Archaeologist: history, ruins and their taboos, surviving the wilds
        paragon(8, "brush_suspicious_block", 0.1F, 300L);
        paragon(8, "open_structure_chest", 0.15F, 200L);
        paragon(8, "use_survival_knowledge_ability", 0.12F, 300L);
        // 7 Appraiser: instantly knows an item's powers and drawbacks
        paragon(7, "use_appraisal_ability", 0.15F, 200L);
        paragon(7, "trade_with_villager", 0.04F, 300L);
        paragon(7, "use_anvil", 0.04F, 300L);
        // 6 Artisan: forges Beyonder items and mechanical artifacts
        paragon(6, "use_manufacturing_ability", 0.15F, 300L);
        paragon(6, "craft_sealed_artifact", 0.3F, 600L);
        paragon(6, "use_smithing_table", 0.05F, 300L);
        // 5 Astronomer: uses real celestial phenomena
        paragon(5, "use_astronomy_ability_at_night", 0.15F, 200L);
        paragon(5, "observe_night_sky", 0.05F, 600L);
        paragon(5, "witness_full_moon", 0.1F, 6000L);
        // 4 Alchemist: gives life and souls to creations
        paragon(4, "build_iron_golem", 0.2F, 1200L);
        paragon(4, "use_golem_creation_paragon_ability", 0.15F, 300L);
        paragon(4, "use_brewing_stand", 0.04F, 300L);
        // 3 Arcane Scholar: becomes knowledge, reads the environment, dissociates
        paragon(3, "read_battle_site", 0.2F, 600L);
        paragon(3, "use_dissociation_ability", 0.12F, 200L);
        paragon(3, "book_read_by_other", 0.15F, 1200L);
        // 2 Knowledge Magister: Principles, Analysis, Mentor
        paragon(2, "use_principles_authority_ability", 0.15F, 200L);
        paragon(2, "use_manufacturing_authority_ability", 0.15F, 300L);
        paragon(2, "student_earns_advancement", 0.2F, 600L);
        // 1 Illuminator: Civilization and Education
        paragon(1, "win_raid", 0.4F, 6000L);
        paragon(1, "cure_zombie_villager", 0.3F, 1200L);
        paragon(1, "use_education_authority_ability", 0.15F, 300L);

        // ---- Hanged Man: secrets, shadows, flesh, degeneration
        // 9 Secrets Suppliant: prays and sacrifices to hidden entities
        hangedMan(9, "complete_ritual", 0.2F, 600L);
        hangedMan(9, "place_candle_in_darkness", 0.05F, 300L);
        hangedMan(9, "use_aura_sensing_ability", 0.12F, 200L);
        // 8 Listener: hears the whispers, mad on the inside
        hangedMan(8, "use_listening_ability", 0.15F, 200L);
        hangedMan(8, "listen_in_deep_dark", 0.05F, 600L);
        hangedMan(8, "endure_low_sanity", 0.08F, 1200L);
        // 7 Shadow Ascetic: lurks in, shapes and curses through shadows
        hangedMan(7, "use_shadow_lurking_ability", 0.12F, 200L);
        hangedMan(7, "use_shadow_curse_ability", 0.15F, 300L);
        hangedMan(7, "kill_in_darkness", 0.05F, 100L);
        // 6 Rose Bishop: Flesh & Blood magic, must keep replenishing flesh
        hangedMan(6, "eat_raw_meat", 0.04F, 200L);
        hangedMan(6, "regenerate_from_low_health", 0.1F, 600L);
        hangedMan(6, "use_flesh_servants_ability", 0.15F, 300L);
        // 5 Shepherd: grazes souls
        hangedMan(5, "use_grazing_ability", 0.2F, 300L);
        hangedMan(5, "use_soul_switching_ability", 0.1F, 200L);
        hangedMan(5, "use_lead", 0.04F, 300L);
        // 4 Black Knight: culls the degenerate in Black Armor
        hangedMan(4, "kill_illager", 0.08F, 100L);
        hangedMan(4, "use_black_armor_ability", 0.12F, 300L);
        hangedMan(4, "use_commandeering_shadows_ability", 0.12F, 200L);
        // 3 Trinity Templar: Shadow Substitute, flesh and blood immortality
        hangedMan(3, "survive_while_critical", 0.1F, 600L);
        hangedMan(3, "kill_while_low_health", 0.1F, 100L);
        hangedMan(3, "use_trinity_ability", 0.15F, 300L);
        // 2 Profane Presbyter: Profane Language and curses
        hangedMan(2, "use_profane_language_ability", 0.15F, 200L);
        hangedMan(2, "use_self_proclamation_ability", 0.15F, 300L);
        hangedMan(2, "use_profane_curse_ability", 0.15F, 300L);
        // 1 Dark Angel: Betrayal, the Ocean of Darkness, the Shadow World
        hangedMan(1, "use_betrayal_ability", 0.2F, 300L);
        hangedMan(1, "use_ocean_of_darkness_ability", 0.15F, 300L);
        hangedMan(1, "stand_in_complete_darkness", 0.02F, 600L);
    }
}
