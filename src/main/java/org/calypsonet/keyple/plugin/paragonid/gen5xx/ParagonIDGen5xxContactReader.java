/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

import org.eclipse.keyple.core.common.KeypleReaderExtension;

/**
 * Paragon ID GEN5XX contact reader specific {@link KeypleReaderExtension}.
 *
 * @since 1.0.0
 */
public interface ParagonIDGen5xxContactReader extends KeypleReaderExtension {

  /**
   * Enables the Innovatron High Speed protocol.
   *
   * <p>When enabled and supported by the SAM, this protocol is prioritized over the ISO protocol.
   *
   * <p>Note 1: This protocol is disabled by default.
   *
   * <p>Note 2: If the SAM does not support the Innovatron High Speed protocol, or if the protocol
   * is not enabled, the ISO protocol will be used (T=0 or T=1).
   *
   * @since 1.0.0
   */
  void enableInnovatronHsp();

  /**
   * Enables the ISO/IEC 7816 T=1 protocol.
   *
   * <p>Note: The default mode is T=0.
   *
   * @since 1.0.0
   */
  void enableIso7816T1();

  /**
   * Sets the FI/DI value for PPS negotiation.
   *
   * @param fiDi the FI/DI value to be set for PPS negotiation. Default value is 0x96. For more
   *     details, please refer to the ISO/IEC 7816 standard defining the PPS protocol.
   * @since 1.0.0
   */
  void setFiDiForPpsNegotiation(byte fiDi);
}
