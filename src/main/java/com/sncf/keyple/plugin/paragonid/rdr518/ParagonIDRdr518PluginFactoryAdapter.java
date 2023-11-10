/* **************************************************************************************
 * Copyright (c) 2023 Calypso Networks Association https://calypsonet.org/
 *
 * See the NOTICE file(s) distributed with this work for additional information
 * regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License 2.0 which is available at http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.rdr518;

import java.util.Map;
import java.util.regex.Pattern;

public class ParagonIDRdr518PluginFactoryAdapter implements ParagonIDRdr518PluginFactory {
  public ParagonIDRdr518PluginFactoryAdapter(
      Pattern contactlessReaderIdentificationFilterPattern, Map<String, String> protocolRulesMap) {}
}
