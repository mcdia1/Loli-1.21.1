package com.anotherstar.lolipickaxe;

import java.util.Random;

public final class RuleChecks {
    public static void main(String[] args) {
        for (float absorption : new float[]{0F, 20F, Float.MAX_VALUE}) {
            float amount = PortRules.voidDamage(Float.MAX_VALUE, Float.MAX_VALUE, absorption);
            assert amount == Float.POSITIVE_INFINITY;
            assert Math.max(0F, 20F - (amount - absorption)) == 0F;
        }
        assert PortRules.voidDamage(Float.MAX_VALUE, 0F, 0F) == 0F;
        assert PortRules.voidDamage(Float.MAX_VALUE, 5F, 0F) == 5F;
        assert PortRules.voidDamage(Float.MAX_VALUE, Float.MAX_VALUE, Float.POSITIVE_INFINITY) == Float.MAX_VALUE;
        System.out.println("Void damage, absorption and damage reductions OK");
        for (int max = 0; max <= 10; max++) {
            for (int current = 0; current <= max; current++) {
                assert PortRules.nextRadius(current, max) == (current < max ? current + 1 : 0);
                for (int offered = 0; offered <= 11; offered++) {
                    assert PortRules.canInstall(current, offered, max) == (offered == current + 1 && offered <= max);
                }
            }
        }
        for (int count = 1; count <= 200; count++) {
            assert PortRules.nextPage(0, -1, count) == count - 1;
            assert PortRules.nextPage(count - 1, 1, count) == 0;
        }
        for (int mask = 0; mask < 32; mask++) {
            assert PortRules.mayModerate((mask&1)!=0, (mask&2)!=0, (mask&4)!=0,
                (mask&8)!=0, (mask&16)!=0) == (mask == 3);
        }
        assert PortRules.accepted(64, 64, 1024, 64) == 0;
        assert PortRules.accepted(64, 64, 29, 100) == 7;
        assert PortRules.validImage(2048, 4096);
        assert !PortRules.validImage(0, 1) && !PortRules.validImage(1, -1);
        assert !PortRules.validImage(4096, 4096) && !PortRules.validImage(4097, 1);
        Random random = new Random(1211);
        for (int i = 0; i < 100000; i++) {
            int total = i < 100 ? PortRules.STACK_LIMIT - i : random.nextInt(PortRules.STACK_LIMIT);
            int visible = Math.min(total, 64);
            int reserve = total - visible;
            int decoded = PortRules.replaceHalf(0, (short)reserve, 0);
            decoded = PortRules.replaceHalf(decoded, (short)(reserve >>> 16), 16);
            assert decoded == reserve;
            int accepted = PortRules.accepted(64, visible, reserve, PortRules.STACK_LIMIT);
            assert total + accepted == Math.min(total + 64, PortRules.STACK_LIMIT);
            int taken = random.nextInt(visible+1);
            int add = PortRules.refill(visible-taken, reserve, 64);
            assert visible-taken+add == Math.min(total-taken, 64);
            assert reserve-add >= 0;
        }
        System.out.println("32 permission combinations, upgrade tiers, mining ranges, page navigation, 100000 storage round trips OK");
    }
}
