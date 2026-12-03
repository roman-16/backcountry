package io.github.roman16.backcountry.mixin;

import com.google.common.collect.ImmutableMultiset;
import com.google.common.collect.Multiset;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.roman16.backcountry.gear.SortOrder;
import java.util.Comparator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "cpw.mods.inventorysorter.SortingHandler", remap = false)
abstract class InventorySorterMixin {
    @WrapOperation(method = "compactInventory", at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/Multisets;copyHighestCountFirst(Lcom/google/common/collect/Multiset;)Lcom/google/common/collect/ImmutableMultiset;"))
    private ImmutableMultiset<Object> backcountry$sortsByName(Multiset<Object> counts, Operation<ImmutableMultiset<Object>> original) {
        ImmutableMultiset.Builder<Object> sorted = ImmutableMultiset.builder();
        counts.entrySet().stream().sorted(Comparator.comparing((Multiset.Entry<Object> entry) -> SortOrder.held(entry.getElement()), SortOrder.STACKS))
                .forEach(entry -> sorted.addCopies(entry.getElement(), entry.getCount()));
        return sorted.build();
    }
}
