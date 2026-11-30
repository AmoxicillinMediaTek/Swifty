package dev.swiftly;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.LanguageAdapterException;
import net.fabricmc.loader.api.ModContainer;

/**
 * Creates the entrypoint objects that Fabric cannot build with plain reflection.
 *
 * <p>Sodium reads the {@code sodium:config_api_user} entrypoint and expects an instance of
 * {@code net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint}. Implementing that interface
 * directly would make Sodium a hard compile-time dependency, so the interface is implemented with
 * a dynamic proxy instead and the option builders are addressed by name in
 * {@link SwiftlySodiumOptions}. Nothing here is touched unless Sodium is installed, so Swiftly
 * keeps working without it.
 */
public final class SwiftlyLanguageAdapter implements LanguageAdapter {
    private static final String SODIUM_CONFIG_ENTRYPOINT =
            "net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint";

    @Override
    @SuppressWarnings("unchecked")
    public <T> T create(ModContainer mod, String value, Class<T> type) throws LanguageAdapterException {
        if (SODIUM_CONFIG_ENTRYPOINT.equals(type.getName())) {
            return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, new SodiumConfigEntrypoint());
        }
        throw new LanguageAdapterException("Swiftly cannot adapt entrypoints of type " + type.getName());
    }

    private static final class SodiumConfigEntrypoint implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            switch (method.getName()) {
                case "registerConfigEarly":
                case "registerConfigLate":
                    try {
                        SwiftlySodiumOptions.register(args[0]);
                    } catch (Throwable failure) {
                        System.err.println("Swiftly: could not add the Sodium options page: " + failure);
                    }
                    return null;
                case "equals":
                    return proxy == args[0];
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "toString":
                    return "SwiftlySodiumConfigEntryPoint";
                default:
                    return null;
            }
        }
    }
}