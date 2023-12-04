/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import org.eclipse.keyple.core.util.Assert;

/**
 * The EcpProperties class represents the properties related to the ECP system. It holds two
 * configuration options: VasupA and VasupB.
 *
 * <p>Note: VASUP stands for Value-Added Service wake UP.
 *
 * @since 1.0.0
 */
public class EcpProperties {
  private final VasupA vasupA;
  private final VasupB vasupB;

  /**
   * {@code VasupA} is an enumeration representing the different possible settings of VASUP type A
   * in a polling loop.
   *
   * @since 1.0.0
   */
  public enum VasupA {
    /** No VASUP frame in type A within the polling loop. */
    DISABLED,
    /** Insert VASUP frame in type A within the polling loop, no RF reset is performed. */
    ENABLED,
    /**
     * Insert VASUP frame in type A within the polling loop, an RF reset is performed after the
     * VASUP frame.
     */
    ENABLED_WITH_RESET_AFTER
  }

  /**
   * {@code VasupB} is an enumeration representing the different possible settings of VASUP type B
   * in a polling loop.
   *
   * @since 1.0.0
   */
  public enum VasupB {
    /** No VASUP frame in type B within the polling loop. */
    DISABLED,
    /** Insert VASUP frame in type B within the polling loop, no RF reset is performed. */
    ENABLED,
    /**
     * Insert VASUP frame in type B within the polling loop, an RF reset is performed after the
     * VASUP frame.
     */
    ENABLED_WITH_RESET_AFTER
  }

  /**
   * Constructs a new instance of the EcpProperties class with the given VasupA and VasupB enums.
   *
   * @param vasupA An instance of the VasupA enum.
   * @param vasupB An instance of the VasupB enum.
   * @throws IllegalArgumentException if one of the arguments is null.
   */
  public EcpProperties(VasupA vasupA, VasupB vasupB) {
    Assert.getInstance().notNull(vasupA, "vasupA").notNull(vasupB, "vasupB");
    this.vasupA = vasupA;
    this.vasupB = vasupB;
  }

  /**
   * Returns the VasupA enum value.
   *
   * @return the VasupA enum value.
   */
  VasupA getVasupA() {
    return vasupA;
  }

  /**
   * Returns the VasupB enum value.
   *
   * @return the VasupB enum value.
   */
  VasupB getVasupB() {
    return vasupB;
  }
}
