package br.com.ifba.infrastructure.mapper;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.modelmapper.config.Configuration;
import org.springframework.stereotype.Component;

@Component
public class ObjectMapperUtil {

    private static final ModelMapper MODEL_MAPPER;

    static {
        MODEL_MAPPER = new ModelMapper();
        MODEL_MAPPER.getConfiguration()
                .setAmbiguityIgnored(true)
                .setMatchingStrategy(MatchingStrategies.STRICT)
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(Configuration.AccessLevel.PRIVATE);
    }

    public <Input, Output> Output map(final Input object, final Class<Output> clazz) {
        Objects.requireNonNull(clazz, "A classe de destino é obrigatória.");
        if (object == null) {
            return null;
        }

        Output converted = invokeConversionMethod(object, clazz);
        if (converted != null) {
            return converted;
        }
        if (clazz.isRecord()) {
            return constructRecord(object, clazz);
        }
        return MODEL_MAPPER.map(object, clazz);
    }

    public <Input, Output> List<Output> mapAll(final Collection<Input> objectList, final Class<Output> clazz) {
        Objects.requireNonNull(objectList, "A coleção de origem é obrigatória.");
        return objectList.stream().map(object -> map(object, clazz)).toList();
    }

    private <Input, Output> Output invokeConversionMethod(final Input source, final Class<Output> destination) {
        Class<?> sourceClass = source.getClass();
        for (Method method : destination.getMethods()) {
            if (method.getName().equals("deEntidade")
                    && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isAssignableFrom(sourceClass)) {
                return invoke(method, null, source, destination);
            }
        }

        for (Method method : sourceClass.getMethods()) {
            if (method.getName().equals("paraEntidade")
                    && method.getParameterCount() == 0
                    && destination.isAssignableFrom(method.getReturnType())) {
                return invoke(method, source, null, destination);
            }
        }
        return null;
    }

    private <Output> Output invoke(
            final Method method,
            final Object target,
            final Object argument,
            final Class<Output> destination) {
        try {
            Object result = argument == null ? method.invoke(target) : method.invoke(target, argument);
            return destination.cast(result);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException(
                    "Falha ao converter " + method.getDeclaringClass().getSimpleName()
                            + " para " + destination.getSimpleName(),
                    exception);
        }
    }

    private <Input, Output> Output constructRecord(final Input source, final Class<Output> destination) {
        try {
            RecordComponent[] components = destination.getRecordComponents();
            Class<?>[] parameterTypes = new Class<?>[components.length];
            Object[] values = new Object[components.length];
            for (int index = 0; index < components.length; index++) {
                RecordComponent component = components[index];
                parameterTypes[index] = component.getType();
                values[index] = readProperty(source, component.getName());
            }
            Constructor<Output> constructor = destination.getDeclaredConstructor(parameterTypes);
            return constructor.newInstance(values);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Falha ao construir o record " + destination.getSimpleName()
                            + " a partir de " + source.getClass().getSimpleName(),
                    exception);
        }
    }

    private Object readProperty(final Object source, final String property) throws ReflectiveOperationException {
        Class<?> sourceClass = source.getClass();
        String capitalized = Character.toUpperCase(property.charAt(0)) + property.substring(1);
        for (String methodName : List.of(property, "get" + capitalized, "is" + capitalized)) {
            try {
                Method accessor = sourceClass.getMethod(methodName);
                return accessor.invoke(source);
            } catch (NoSuchMethodException ignored) {
            }
        }

        for (Class<?> type = sourceClass; type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(property);
                field.setAccessible(true);
                return field.get(source);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException("Propriedade não encontrada: " + property);
    }
}
