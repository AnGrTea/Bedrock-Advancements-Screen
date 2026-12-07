package angrtea.bas.mixin;

import angrtea.bas.Config;
import net.minecraft.advancements.DisplayInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DisplayInfo.class)
public class DisplayInfoMixin {
    @Inject(method = "hidden", at = @At("HEAD"), cancellable = true)
    private void isHidden(CallbackInfoReturnable<Boolean> cir) {
        if(Config.showHiddenAdvancements) cir.setReturnValue(false);
    }
}
