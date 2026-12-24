// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import java.time.LocalDate;
import java.time.Month;

final class ChristmasEdition {
    private ChristmasEdition() {}

    static boolean isChristmasDay() {
        LocalDate today = LocalDate.now();
        return today.getMonth() == Month.DECEMBER && today.getDayOfMonth() == 25;
    }
}
