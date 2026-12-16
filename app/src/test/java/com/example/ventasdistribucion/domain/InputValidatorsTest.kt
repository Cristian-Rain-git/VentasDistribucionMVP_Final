package com.example.ventasdistribucion.domain

import org.junit.Assert.*
import org.junit.Test

class InputValidatorsTest {
    @Test fun emailMustHaveValidFormat() { assertTrue(InputValidators.validEmail("alguien@demo.cl")); assertFalse(InputValidators.validEmail("correo-invalido")) }
    @Test fun requiredFieldsRejectBlanks() { assertTrue(InputValidators.validRequired("Ana", "123")); assertFalse(InputValidators.validRequired("", "123")) }
    @Test fun pricesMustBeNonNegativeNumbers() { assertTrue(InputValidators.validPrice("1200.5")); assertTrue(InputValidators.validPrice("0")); assertFalse(InputValidators.validPrice("-1")); assertFalse(InputValidators.validPrice("abc")) }
    @Test fun quantitiesMustBePositiveIntegers() { assertTrue(InputValidators.validQuantity("2")); assertFalse(InputValidators.validQuantity("0")); assertFalse(InputValidators.validQuantity("1.5")) }
}
