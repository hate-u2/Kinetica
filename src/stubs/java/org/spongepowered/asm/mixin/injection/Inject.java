package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;@Retention(RetentionPolicy.RUNTIME)public @interface Inject{String[] method();At[] at();boolean remap() default true;int require() default -1; boolean cancellable() default false;}
