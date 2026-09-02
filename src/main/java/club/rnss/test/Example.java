package club.rnss.test;

import club.rnss.hawk.HawkAnnotation;

public class Example {

    static int counter = 0;

    interface Adder {
        int add(int a, int b);
    }

    static class Box {
        int value;
        Box(int v) { value = v; }
        int get() { return value; }
    }

    @HawkAnnotation
    public static int test2(int x) {
        if (x == 5) {
            return 1;
        } else {
            return 0;
        }
    }

    @HawkAnnotation
    public static int tester() {
        // constants, locals, arithmetic
        int x = 5;
        long l = x;
        double d = (double) l;
        float f = (float) d;
        x += (int) f;

        // object + fields
        Box box = new Box(10);
        box.value += x;
        counter = box.get();

        // arrays
        int[] arr = new int[]{1, 2, 3};
        arr[1] = counter;

        // multi array
        int[][] grid = new int[2][2];
        grid[1][0] = arr[1];

        // instanceof + cast
        Object obj = box;
        if (obj instanceof Box) {
            ((Box) obj).value++;
        }

        // lambda (invokedynamic)
        Adder adder = (a, b) -> a + b;
        int sum = adder.add(grid[1][0], box.value);

        // tableswitch
        switch (sum & 3) {
            case 0: sum += 1; break;
            case 1: sum += 2; break;
            case 2: sum += 3; break;
            default: sum += 4;
        }

        // lookupswitch
        switch (sum) {
            case 17: sum *= 2; break;
            case 42: sum += 5; break;
            case 99: sum -= 1; break;
            default: sum += 7;
        }

        // long/double compare
        if (l < 20L) sum++;
        if (Double.compare(d, 5.0) == 0) sum++;

        // monitor enter/exit
        synchronized (box) {
            sum += box.value;
        }

        // try/catch + throw
        try {
            if (sum > 0) throw new Exception("ok");
        } catch (Exception e) {
            sum += e.getMessage().length();
        }

        return sum;
    }

    public static void main(String[] args) {
        System.out.println(tester());
        System.out.println(test2(3));
    }
}