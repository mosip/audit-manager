package io.mosip.kernel.auditmanager.config;

import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.kernel.logger.logback.factory.Logfactory;

/**
 * Factory for kernel-core SLF4J loggers (do not add kernel-logger-logback).
 *
 * @author Bal Vikash Sharma
 * @since 1.0.0
 */
public class LoggerConfiguration {

	/**
	 * Hidden constructor; use {@link #logConfig(Class)}.
	 */
	private LoggerConfiguration() {
	}

	/**
	 * Returns the kernel SLF4J logger for {@code clazz}.
	 *
	 * @param clazz calling class
	 * @return logger
	 */
	public static Logger logConfig(Class<?> clazz) {
		return Logfactory.getSlf4jLogger(clazz);
	}
}
