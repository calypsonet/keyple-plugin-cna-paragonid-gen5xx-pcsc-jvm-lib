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
import java.util.Map;
import org.eclipse.keyple.core.common.KeyplePluginExtension;
import org.eclipse.keyple.plugin.pcsc.PcscReader;

/**
 * Paragon ID GEN5XX specific {@link KeyplePluginExtension}.
 *
 * @since 1.0.0
 */
public interface ParagonIDGen5xxPlugin extends KeyplePluginExtension {

  /**
   * Returns all discovered GEN5XX devices, keyed by terminal name.
   *
   * <p>The terminal name matches the contactless reader name exposed by the standard Keyple PC/SC
   * plugin for the same physical device, allowing the application to correlate contactless readers,
   * SAM slots and device configuration.
   *
   * @return A not null, possibly empty map of {@link ParagonIDGen5xxDevice} instances keyed by
   *     terminal name.
   * @since 2.0.0
   */
  Map<String, ParagonIDGen5xxDevice> getDevices();

  /**
   * Refreshes the plugin with the current set of PC/SC readers.
   *
   * <p>This method performs a differential update of the SAM readers managed by this plugin:
   *
   * <ul>
   *   <li>SAM readers whose parent PC/SC reader is no longer present are removed.
   *   <li>SAM readers for newly connected PC/SC readers are added.
   *   <li>SAM readers for PC/SC readers that were already present are preserved unchanged.
   * </ul>
   *
   * <p>Call this method when the set of connected PC/SC readers changes, typically in response to a
   * reader connection or disconnection event from the standard Keyple PC/SC plugin used in
   * observable mode.
   *
   * @param pcscReaders The current complete list of PC/SC readers exposed by the standard PC/SC
   *     plugin.
   * @since 2.0.0
   */
  void refresh(Collection<PcscReader> pcscReaders);
}
