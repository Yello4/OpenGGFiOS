package com.openggf.ios;

import com.openggf.tools.nativeimage.NativeJsonMetadata;

import org.graalvm.nativeimage.hosted.Feature;
import org.graalvm.nativeimage.hosted.RuntimeReflection;

/** Build-time registration for the iOS image: Jackson-bound engine records (as the desktop image does). */
public final class IosFeature implements Feature {
    @Override public void beforeAnalysis(BeforeAnalysisAccess access) {
        try {
            int count = 0;
            for (Class<?> type : NativeJsonMetadata.types()) {
                RuntimeReflection.register(type);
                RuntimeReflection.register(type.getDeclaredFields());
                RuntimeReflection.register(type.getDeclaredMethods());
                if (type.isRecord()) {
                    RuntimeReflection.registerAllRecordComponents(type);
                    RuntimeReflection.register(type.getDeclaredConstructors());
                }
                count++;
            }
            System.out.println("IosFeature: registered " + count + " JSON types for reflection");
        } catch (ClassNotFoundException missing) {
            throw new IllegalStateException("Engine JSON metadata roots moved", missing);
        }
    }
}
