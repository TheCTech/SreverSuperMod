package net.ramslayer.sreversupermod.mixin;

import net.minecraft.advancement.AdvancementDisplay;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.advancement.PlacedAdvancement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.advancement.AdvancementObtainedStatus;
import net.minecraft.client.gui.screen.advancement.AdvancementWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Language;
import net.ramslayer.sreversupermod.power.AdvancementCategoriesClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

// Advancement screen widgets: longer titles, Speedrunner buff line in the tooltip, not-yet-revealed advancements drawn as empty outlines
// with a "Hidden Advancement" tooltip, and ones behind such an outline drawn as a gray frame with no icon and "Parent not unlocked" in place of the title
@Mixin(AdvancementWidget.class)
public class AdvancementWidgetMixin {
    @Shadow @Final private PlacedAdvancement advancement;
    @Shadow @Final private AdvancementDisplay display;
    @Shadow @Final private List<AdvancementWidget> children;
    @Shadow @Final private MinecraftClient client;
    @Shadow private AdvancementProgress progress;
    @Shadow @Final private int x;
    @Shadow @Final private int y;

    @Shadow @Final private OrderedText title;
    @Shadow @Final private List<OrderedText> description;

    @Shadow private int getProgressWidth() { throw new AssertionError(); }
    @Shadow private List<StringVisitable> wrapDescription(Text text, int width) { throw new AssertionError(); }

    // Tooltip used while the advancement is an outline
    @Unique private OrderedText hiddenTitle;
    @Unique private List<OrderedText> hiddenDescription;
    @Unique private int hiddenWidth;
    // Description with the bonus line in gold, or null when there is no bonus line
    @Unique private List<OrderedText> doneDescription;
    // Tooltip used while a parent above it is still hidden: "Parent not unlocked" as the title, then the real description
    @Unique private OrderedText lockedTitle;
    @Unique private List<OrderedText> lockedDescription;
    @Unique private int lockedWidth;

    // Vanilla cuts titles off at 163 pixels, this gives longer titles some more room
    // (enough for "Great Quantities of Lightnings at the Same Time")
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 163))
    private int longerTitles(int width) {
        return 260;
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/text/Texts;setStyleIfAbsent(Lnet/minecraft/text/MutableText;Lnet/minecraft/text/Style;)Lnet/minecraft/text/MutableText;"),
            index = 0)
    private MutableText speedrunnerTooltipLine(MutableText description) {
        Text line = AdvancementCategoriesClient.tooltipLine(advancement, false);
        return line == null ? description : description.append("\n").append(line);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void speedrunnerHiddenTooltip(CallbackInfo ci) {
        Text title = Text.translatable("advancements.sreversupermod.speedrunner.hidden.title");
        MutableText description = Text.translatable("advancements.sreversupermod.speedrunner.hidden.description");
        Text line = AdvancementCategoriesClient.tooltipLine(advancement, false);
        if (line != null) description.append("\n").append(line);

        // Same description with the bonus line in gold, shown once the advancement is done
        Text doneLine = AdvancementCategoriesClient.tooltipLine(advancement, true);
        if (doneLine != null) {
            MutableText done = Texts.setStyleIfAbsent(display.getDescription().copy().append("\n").append(doneLine),
                    Style.EMPTY.withColor(display.getFrame().getTitleFormat()));
            doneDescription = Language.getInstance().reorder(wrapDescription(done, 29 + client.textRenderer.getWidth(this.title) + getProgressWidth()));
        }

        hiddenTitle = title.asOrderedText();
        int width = 29 + client.textRenderer.getWidth(title) + getProgressWidth();
        hiddenDescription = Language.getInstance().reorder(wrapDescription(description, width));
        for (OrderedText text : hiddenDescription) width = Math.max(width, client.textRenderer.getWidth(text));
        hiddenWidth = width + 3 + 5;

        // Behind a hidden parent: "Parent not unlocked" instead of the title, no icon, but the real description
        Text lockedTitleText = Text.translatable("advancements.sreversupermod.parent_locked");
        lockedTitle = lockedTitleText.asOrderedText();
        lockedDescription = this.description;
        int lockedTextWidth = 29 + client.textRenderer.getWidth(lockedTitleText) + getProgressWidth();
        for (OrderedText text : lockedDescription) lockedTextWidth = Math.max(lockedTextWidth, client.textRenderer.getWidth(text));
        lockedWidth = lockedTextWidth + 3 + 5;
    }

    @Unique
    private boolean isBehindHidden() {
        return AdvancementCategoriesClient.isBehindHidden(advancement, progress);
    }

    @Unique
    private boolean isOutline() {
        return AdvancementCategoriesClient.isOutline(advancement, progress);
    }

    @Inject(method = "renderWidgets", at = @At("HEAD"), cancellable = true)
    private void speedrunnerOutline(DrawContext context, int x, int y, CallbackInfo ci) {
        if (isOutline()) {
            context.setShaderColor(0.35f, 0.35f, 0.35f, 0.6f);
            context.drawGuiTexture(AdvancementObtainedStatus.UNOBTAINED.getFrameTexture(display.getFrame()), x + this.x + 3, y + this.y, 26, 26);
            context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        } else if (isBehindHidden()) {
            // A parent is still hidden: gray frame, no icon
            context.setShaderColor(0.5f, 0.5f, 0.5f, 1.0f);
            context.drawGuiTexture(AdvancementObtainedStatus.UNOBTAINED.getFrameTexture(display.getFrame()), x + this.x + 3, y + this.y, 26, 26);
            context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        } else if (AdvancementCategoriesClient.isDimmed(advancement, progress)) {
            // Parent not done yet: grayer frame
            context.setShaderColor(0.65f, 0.65f, 0.65f, 1.0f);
            context.drawGuiTexture(AdvancementObtainedStatus.UNOBTAINED.getFrameTexture(display.getFrame()), x + this.x + 3, y + this.y, 26, 26);
            context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            context.drawItemWithoutEntity(display.getIcon(), x + this.x + 8, y + this.y + 5);
        } else {
            return;
        }
        for (AdvancementWidget child : children) child.renderWidgets(context, x, y);
        ci.cancel();
    }

    // Vanilla never hovers hidden advancements; outlines get the hidden tooltip instead
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void speedrunnerOutlineHover(int originX, int originY, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (!isOutline()) return;
        int left = originX + x;
        int top = originY + y;
        cir.setReturnValue(mouseX >= left && mouseX <= left + 26 && mouseY >= top && mouseY <= top + 26);
    }

    @Redirect(method = "drawTooltip", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screen/advancement/AdvancementWidget;title:Lnet/minecraft/text/OrderedText;"))
    private OrderedText speedrunnerHiddenTitle(AdvancementWidget widget) {
        return isOutline() ? hiddenTitle : isBehindHidden() ? lockedTitle : title;
    }

    @Redirect(method = "drawTooltip", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screen/advancement/AdvancementWidget;description:Ljava/util/List;"))
    private List<OrderedText> speedrunnerHiddenDescription(AdvancementWidget widget) {
        if (isOutline()) return hiddenDescription;
        if (isBehindHidden()) return lockedDescription;
        return doneDescription != null && progress != null && progress.isDone() ? doneDescription : description;
    }

    @Redirect(method = "drawTooltip", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screen/advancement/AdvancementWidget;width:I"))
    private int speedrunnerHiddenWidth(AdvancementWidget widget) {
        return isOutline() ? hiddenWidth : isBehindHidden() ? lockedWidth : widget.getWidth();
    }

    // No icon on hidden advancements or ones behind them
    @Redirect(method = "drawTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawItemWithoutEntity(Lnet/minecraft/item/ItemStack;II)V"))
    private void speedrunnerHiddenIcon(DrawContext context, ItemStack stack, int x, int y) {
        if (!isOutline() && !isBehindHidden()) context.drawItemWithoutEntity(stack, x, y);
    }
}
