package vazkii.patchouli.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import vazkii.patchouli.client.handler.TooltipHandler;

// PORT-26.4: slots are widgets that draw their own tooltips now, so the quick lookup asks for the hovered slot
@Mixin(AbstractContainerScreen.class)
public abstract class MixinAbstractContainerScreen {
	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Shadow
	protected abstract SlotWidget getHoveredSlot();

	@Inject(at = @At("HEAD"), method = "extractCarriedItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	public void patchouli_onExtractTooltip(GuiGraphicsExtractor extractor, CallbackInfo info) {
		SlotWidget hovered = getHoveredSlot();
		if (hovered != null && hovered.slot().hasItem() && menu.getCarried().isEmpty()) {
			TooltipHandler.onTooltip(extractor, hovered.slot().getItem(), extractor.mouseX(), extractor.mouseY());
		}
	}
}
