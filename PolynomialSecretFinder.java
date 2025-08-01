
import org.json.JSONObject;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.math.BigInteger;

public class PolynomialSecretFinder {

    public static void main(String[] args) throws Exception {
        // 1. Read the JSON file as a string
        String content = new String(Files.readAllBytes(Paths.get("input.json")));
        JSONObject json = new JSONObject(content);

        // 2. Read n, k
        JSONObject keys = json.getJSONObject("keys");
        int n = keys.getInt("n");
        int k = keys.getInt("k");

        // 3. Decode (x, y) points from their specified bases
        List<Map.Entry<BigInteger, BigInteger>> points = new ArrayList<>();
        for (Object keyObj : json.keySet()) {
            String key = keyObj.toString();
            if (key.equals("keys")) {
                continue; // skip the "keys" object
            }
            BigInteger x = new BigInteger(key);
            JSONObject root = json.getJSONObject(key);
            int base = Integer.parseInt(root.getString("base"));
            String yEncoded = root.getString("value");
            BigInteger y = new BigInteger(yEncoded, base);
            points.add(new AbstractMap.SimpleEntry<>(x, y));
        }

        // 4. Use only first k points for interpolation
        points = points.subList(0, k);

        // 5. Compute Lagrange interpolation at x = 0:
        // f(0) = sum_i y_i * product_{j!=i} (-x_j)/(x_i - x_j)
        BigInteger cNumer = BigInteger.ZERO; // numerator accumulator
        BigInteger cDenom = BigInteger.ONE;  // denominator accumulator

        for (int i = 0; i < points.size(); i++) {
            BigInteger xi = points.get(i).getKey();
            BigInteger yi = points.get(i).getValue();

            BigInteger numer = BigInteger.ONE;
            BigInteger denom = BigInteger.ONE;

            for (int j = 0; j < points.size(); j++) {
                if (i == j) {
                    continue;
                }
                BigInteger xj = points.get(j).getKey();

                numer = numer.multiply(xj.negate());       // multiply by (-x_j)
                denom = denom.multiply(xi.subtract(xj));   // multiply by (x_i - x_j)
            }

            BigInteger termNumer = yi.multiply(numer);
            BigInteger termDenom = denom;

            // Add term fraction to sum: cNumer/cDenom + termNumer/termDenom
            cNumer = cNumer.multiply(termDenom).add(termNumer.multiply(cDenom));
            cDenom = cDenom.multiply(termDenom);
        }

        // 6. Reduce fraction by gcd
        BigInteger gcd = cNumer.gcd(cDenom);
        cNumer = cNumer.divide(gcd);
        cDenom = cDenom.divide(gcd);

        // Normalize denominator sign to be positive
        if (cDenom.signum() < 0) {
            cDenom = cDenom.negate();
            cNumer = cNumer.negate();
        }

        // 7. Check that denominator is 1 (secret is an integer)
        if (!cDenom.equals(BigInteger.ONE)) {
            throw new ArithmeticException("Result is not an integer: denominator = " + cDenom);
        }

        BigInteger secretC = cNumer;

        System.out.println("The secret c is: " + secretC);
    }
}
