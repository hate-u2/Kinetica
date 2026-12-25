package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;@Retention(RetentionPolicy.RUNTIME)public @interface Redirect{String[] method();At at();boolean remap() default true;int require() default -1;}
