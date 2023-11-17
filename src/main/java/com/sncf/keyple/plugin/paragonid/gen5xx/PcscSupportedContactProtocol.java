/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

/**
 * Non-exhaustive list of protocols supported by common contact PC/SC readers.
 *
 * <p>TODO Improve protocol identification
 *
 * @since 1.0.0
 */
public enum PcscSupportedContactProtocol {

  /**
   * ISO7816-3 Card (unspecified communication protocol)<br>
   * Default rule = <b>{@code 3.*}</b>
   *
   * @since 1.0.0
   */
  ISO_7816_3("3.*"),
  /**
   * ISO7816-3 Card communicating with T=0 protocol<br>
   * Default rule = <b>{@code 3.*}</b>
   *
   * @since 1.0.0
   */
  ISO_7816_3_T0("3.*"),
  /**
   * ISO7816-3 Card communicating with T=1 protocol<br>
   * Default rule = <b>{@code 3.*}</b>
   *
   * @since 1.0.0
   */
  ISO_7816_3_T1("3.*");

  private final String defaultRule;

  /**
   * (private-package)<br>
   * Gets the default associated to the protocol.
   *
   * @return A byte
   * @since 1.0.0
   */
  String getDefaultRule() {
    return defaultRule;
  }

  /**
   * Constructor
   *
   * @param defaultRule The default rule.
   * @since 1.0.0
   */
  PcscSupportedContactProtocol(String defaultRule) {
    this.defaultRule = defaultRule;
  }
}
