/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

/**
 * Provider for the {@link ParagonIDGen5xxPluginFactory}.
 *
 * @since 1.0.0
 */
public final class ParagonIDGen5xxPluginFactoryProvider {

  // Private constructor to prevent instantiation of this class
  private ParagonIDGen5xxPluginFactoryProvider() {}

  /**
   * Returns a new instance of {@link ParagonIDGen5xxPluginFactory}.
   *
   * @return A non-null {@link ParagonIDGen5xxPluginFactory}.
   * @since 1.0.0
   */
  public static ParagonIDGen5xxPluginFactory getFactory() {
    return new ParagonIDGen5xxPluginFactoryAdapter();
  }
}
