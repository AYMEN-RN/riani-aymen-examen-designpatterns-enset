package com.logistique.aspect;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AspectProxyFactory {

    private static final Logger LOGGER = Logger.getLogger(AspectProxyFactory.class.getName());
    private static final DateTimeFormatter HORODATAGE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private AspectProxyFactory() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T createProxy(T target, Class<T> interfaceType) {
        Objects.requireNonNull(target, "La cible ne peut pas etre null");
        Objects.requireNonNull(interfaceType, "Le type d'interface ne peut pas etre null");

        if (!interfaceType.isInterface()) {
            throw new IllegalArgumentException(
                    "Le type fourni doit etre une interface : " + interfaceType.getName());
        }
        if (!interfaceType.isInstance(target)) {
            throw new IllegalArgumentException(
                    "La cible n'implemente pas l'interface " + interfaceType.getName());
        }

        ClassLoader classLoader = interfaceType.getClassLoader();
        if (classLoader == null) {
            classLoader = target.getClass().getClassLoader();
        }

        InvocationHandler handler = new SecuredInvocationHandler(target, interfaceType);
        return (T) Proxy.newProxyInstance(
                classLoader,
                new Class<?>[]{interfaceType},
                handler);
    }

    private static final class SecuredInvocationHandler implements InvocationHandler {

        private final Object target;
        private final Class<?> interfaceType;
        private final SecurityContext securityContext = SecurityContext.getInstance();

        private SecuredInvocationHandler(Object target, Class<?> interfaceType) {
            this.target = target;
            this.interfaceType = interfaceType;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(target, args);
            }

            String arguments = args == null ? "[]" : Arrays.toString(args);
            journaliser("APPEL " + method.getName() + arguments);

            SecuredOperation securedOperation = trouverAnnotation(method);
            if (securedOperation != null) {
                String roleRequis = securedOperation.role();
                String roleCourant = securityContext.getCurrentRole();
                if (roleCourant == null || !roleRequis.equalsIgnoreCase(roleCourant)) {
                    SecurityAccessException refus = new SecurityAccessException(
                            "Acces refuse a la methode '" + method.getName()
                                    + "' : role requis '" + roleRequis
                                    + "', role courant '" + (roleCourant == null ? "AUCUN" : roleCourant)
                                    + "' (utilisateur : "
                                    + (securityContext.getCurrentUser() == null
                                    ? "ANONYME" : securityContext.getCurrentUser()) + ")");
                    journaliser("EXCEPTION: [" + refus.getClass().getSimpleName() + "] " + refus.getMessage());
                    throw refus;
                }
            }

            try {
                Object resultat = method.invoke(target, args);
                String issue = method.getReturnType() == void.class
                        ? "void"
                        : String.valueOf(resultat);
                journaliser("SUCCES " + method.getName() + " -> " + issue);
                return resultat;
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                journaliser("EXCEPTION: [" + cause.getClass().getSimpleName() + "] " + cause.getMessage());
                throw cause;
            } catch (Throwable t) {
                journaliser("EXCEPTION: [" + t.getClass().getSimpleName() + "] " + t.getMessage());
                throw t;
            }
        }

        private SecuredOperation trouverAnnotation(Method method) {
            SecuredOperation annotation = method.getAnnotation(SecuredOperation.class);
            if (annotation != null) {
                return annotation;
            }
            try {
                Method interfaceMethod = interfaceType.getMethod(
                        method.getName(), method.getParameterTypes());
                annotation = interfaceMethod.getAnnotation(SecuredOperation.class);
                if (annotation != null) {
                    return annotation;
                }
            } catch (NoSuchMethodException ignored) {
            }
            try {
                Method targetMethod = target.getClass().getMethod(
                        method.getName(), method.getParameterTypes());
                return targetMethod.getAnnotation(SecuredOperation.class);
            } catch (NoSuchMethodException ignored) {
                return null;
            }
        }

        private void journaliser(String message) {
            String utilisateur = securityContext.getCurrentUser() == null
                    ? "ANONYME" : securityContext.getCurrentUser();
            String role = securityContext.getCurrentRole() == null
                    ? "AUCUN" : securityContext.getCurrentRole();
            LOGGER.log(Level.INFO, () -> LocalDateTime.now().format(HORODATAGE)
                    + " [" + utilisateur + "/" + role + "] " + message);
        }
    }
}
