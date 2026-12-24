fun main() {
    val items = mutableListOf("A", "B", "C", "D")
    val locked = setOf(1) // B is locked at index 1
    
    // We want to move D (index 3) up by 1 logical step
    // Crossing C (index 2) -> Swap 3 and 2.
    // Result: A, B, D, C
    
    // Now D is at 2. We want to move D (index 2) up across B (index 1).
    // B is locked. We can't swap 2 and 1.
    // Instead we find the next unlocked slot going up.
    // The next unlocked slot is 0.
    // So we move the item at 0 to 2, and D to 0.
    // Result: D, B, A, C
}
