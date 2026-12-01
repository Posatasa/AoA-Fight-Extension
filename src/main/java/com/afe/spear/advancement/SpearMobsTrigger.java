package com.afe.spear.advancement;

import com.google.gson.JsonObject;
import com.afe.spear.Spears;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.criterion.AbstractCriterionTrigger;
import net.minecraft.advancements.criterion.CriterionInstance;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.loot.ConditionArrayParser;
import net.minecraft.loot.ConditionArraySerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Custom criterion "spears:spear_mobs" - the 1.20.1 resource pack used the 1.21.11 vanilla trigger
 * "minecraft:spear_mobs", which does not exist on 1.16.5. Registering our own trigger lets the
 * "Mob Kabob" advancement work exactly as intended (N mobs pierced during one charge).
 */
public class SpearMobsTrigger extends AbstractCriterionTrigger<SpearMobsTrigger.Instance> {
    private static final ResourceLocation ID = new ResourceLocation(Spears.MOD_ID, "spear_mobs");

    public static final SpearMobsTrigger INSTANCE = CriteriaTriggers.register(new SpearMobsTrigger());

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Instance createInstance(JsonObject json, EntityPredicate.AndPredicate player,
                                      ConditionArrayParser parser) {
        int count = json.has("count") ? json.get("count").getAsInt() : 0;
        return new Instance(player, count);
    }

    public void trigger(ServerPlayerEntity player, int piercedMobs) {
        this.trigger(player, instance -> piercedMobs >= instance.count);
    }

    public static final class Instance extends CriterionInstance {
        private final int count;

        public Instance(EntityPredicate.AndPredicate player, int count) {
            super(ID, player);
            this.count = count;
        }

        @Override
        public JsonObject serializeToJson(ConditionArraySerializer serializer) {
            JsonObject json = super.serializeToJson(serializer);
            json.addProperty("count", count);
            return json;
        }
    }
}
