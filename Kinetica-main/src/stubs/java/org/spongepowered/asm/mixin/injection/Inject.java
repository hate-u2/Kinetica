package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;@Retention(RetentionPolicy.RUNTIME)public @interface Inject{String[] method();At[] at();boolean remap() default true;boolean cancellable() default false;}
