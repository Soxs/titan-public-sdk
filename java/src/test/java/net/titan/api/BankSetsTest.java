package net.titan.api;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BankSetsTest {
    @Test
    void bankCategoriesMatchNativeCatalog() throws IOException {
        try (InputStream input = BankSetsTest.class.getResourceAsStream("bank_sets.h")) {
            assumeTrue(input != null, "The Java-only checkout has no native bank catalog");
            String header = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                .replaceAll("//[^\r\n]*", "");
            assertArrayEquals(nativeIds(header, "kBooths"), BankSets.BOOTHS);
            assertArrayEquals(nativeIds(header, "kChests"), BankSets.CHESTS);
            assertArrayEquals(nativeIds(header, "kDepositBoxes"), BankSets.DEPOSIT_BOXES);
        }
    }

    @Test
    void bankLookupIncludesBoothsAndChestsAndExcludesDepositBoxes() {
        for (int id : BankSets.BOOTHS) assertTrue(BankSets.isBankObject(id), "Booth " + id);
        for (int id : BankSets.CHESTS) assertTrue(BankSets.isBankObject(id), "Chest " + id);
        for (int id : BankSets.DEPOSIT_BOXES) assertFalse(BankSets.isBankObject(id), "Deposit box " + id);
        assertTrue(BankSets.isBankObject(BankSets.GRAND_EXCHANGE_BOOTH));
        assertTrue(BankSets.isBankObject(BankSets.EXTRA_BOOTH_ID));
    }

    private static int[] nativeIds(String header, String name) {
        Matcher array = Pattern.compile("\\b" + name + "\\s*=\\s*\\{([^}]*)\\}").matcher(header);
        assertTrue(array.find(), "Missing native array " + name);
        return Arrays.stream(array.group(1).split(","))
            .map(String::trim)
            .filter(token -> !token.isEmpty())
            .mapToInt(Integer::parseInt)
            .toArray();
    }
}
