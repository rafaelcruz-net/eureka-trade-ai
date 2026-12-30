package com.memetrade.testsupport;

/**
 * The only maker of test CPFs (261229-cadastro-usuario, BR8.2; team.md "Dados de teste do cadastro"): test code, a
 * fixed seed and no person. The number {@code n} always gives the same CPF, and two numbers never give the same one,
 * because the seed walks the 9 digits by a step that has no factor in common with their total.
 */
public final class TestCpfs {

    private static final long TOTAL = 1_000_000_000L;
    private static final long SEED = 261_229_001L;
    private static final long STEP = 618_033_989L;

    private TestCpfs() {}

    /** The 11 digits of the synthetic CPF number {@code n}, with the two check digits right. */
    public static String number(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("The number of a test CPF starts at 0.");
        }
        String base = String.format("%09d", (SEED + STEP * n) % TOTAL);
        int first = checkDigit(base);
        return base + first + checkDigit(base + first);
    }

    /** The same CPF written with dots and hyphen. */
    public static String punctuated(int n) {
        String digits = number(n);
        return digits.substring(0, 3) + "." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-"
                + digits.substring(9);
    }

    private static int checkDigit(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (digits.length() + 1 - i);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }
}
