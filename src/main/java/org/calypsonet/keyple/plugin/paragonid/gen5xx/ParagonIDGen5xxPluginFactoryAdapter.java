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
import org.eclipse.keyple.core.common.CommonApiProperties;
import org.eclipse.keyple.core.plugin.PluginApiProperties;
import org.eclipse.keyple.core.plugin.spi.PluginFactorySpi;
import org.eclipse.keyple.core.plugin.spi.PluginSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;

/**
 * Implements the {@link ParagonIDGen5xxPluginFactory} and {@link PluginFactorySpi} interfaces.
 *
 * @since 1.0.0
 */
class ParagonIDGen5xxPluginFactoryAdapter
    implements ParagonIDGen5xxPluginFactory, PluginFactorySpi {

  private final Collection<PcscReader> pcscReaders;

  ParagonIDGen5xxPluginFactoryAdapter(Collection<PcscReader> pcscReaders) {
    this.pcscReaders = pcscReaders;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getPluginApiVersion() {
    return PluginApiProperties.VERSION;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getCommonApiVersion() {
    return CommonApiProperties.VERSION;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getPluginName() {
    return ParagonIDGen5xxConstants.PLUGIN_NAME;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public PluginSpi getPlugin() {
    return new ParagonIDGen5xxPluginAdapter(pcscReaders);
  }
}
