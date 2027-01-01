package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProductTest {
    @Test
    public void readsPrices() {
        assertEquals(5000, Product.parsePrice("50"));
        assertEquals(5050, Product.parsePrice(" 50.5 "));
        assertEquals(5005, Product.parsePrice("50,05"));
        assertEquals(1, Product.parsePrice("0.01"));
        assertEquals(Product.MAX_PRICE, Product.parsePrice("1000000"));
    }

    @Test
    public void rejectsBadPrices() {
        for (String bad : new String[]{null, "", "0", "0.00", "-5", "abc", "1.234", ".5", "5.",
                "1.2.3", "1000000.01", "99999999"}) {
            assertEquals(String.valueOf(bad), -1, Product.parsePrice(bad));
        }
    }

    @Test
    public void formattedPricesReadBackUnchanged() {
        assertEquals("50", Product.formatPrice(5000));
        assertEquals("50.05", Product.formatPrice(5005));
        for (long tenge = 1; tenge < 20000; tenge++) {
            assertEquals(tenge, Product.parsePrice(Product.formatPrice(tenge)));
        }
    }

    @Test
    public void readsQuantities() {
        assertEquals(0, Product.parseQuantity("0"));
        assertEquals(12, Product.parseQuantity(" 12 "));
        for (String bad : new String[]{null, "", "-1", "1.5", "x", "1000001", "99999999999"}) {
            assertEquals(String.valueOf(bad), -1, Product.parseQuantity(bad));
        }
    }

    @Test
    public void searchIgnoresCaseAndSpaces() {
        Product product = new Product("1", "Paracetamol 500", 100, 1);
        assertTrue(product.matches(""));
        assertTrue(product.matches(" CETA "));
        assertFalse(product.matches("aspirin"));
    }

    @Test
    public void knowsWhichMedicineItIsAndWhatIsLeft() {
        Product product = new Product("p", "Aspirin 500 mg", 100, 5);
        assertTrue(product.isMedicine("aspirin"));
        assertTrue(product.isMedicine("Aspirin 500 mg"));
        assertFalse(product.isMedicine("Aspirin 100"));
        assertFalse(product.isMedicine("Asp"));
        assertEquals(3, product.quantityAfter(2));
        assertEquals(0, product.quantityAfter(9));
    }
}
