/* **************************************************************************************
 * Copyright (c) 2026 Calypso Networks Association https://www.calypsonet.org/
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * See the NOTICE file(s) distributed with this work for additional information
 * regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License 2.0 which is available at http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

import java.util.Collection;
import org.eclipse.keyple.core.util.Assert;
import org.eclipse.keyple.plugin.pcsc.PcscReader;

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
   * @param pcscReaders The PC/SC readers to be scanned for Gen5xx devices. These are obtained from
   *     the standard PC/SC Keyple plugin before registering this plugin.
   * @return A non-null {@link ParagonIDGen5xxPluginFactory}.
   * @since 1.0.0
   */
  public static ParagonIDGen5xxPluginFactory provideFactory(Collection<PcscReader> pcscReaders) {
    Assert.getInstance().notNull(pcscReaders, "pcscReaders must not be null");
    return new ParagonIDGen5xxPluginFactoryAdapter(pcscReaders);
  }
}
