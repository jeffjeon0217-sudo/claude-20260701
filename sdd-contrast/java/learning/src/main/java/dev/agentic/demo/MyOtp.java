package dev.agentic.demo;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 학습자 구현 (바이브 라운드) — spec.md 없이 아래 설명과 {@link Otp} 인터페이스 주석만 보고 짠 것이다.
 *
 * 설명으로 받은 계약:
 *   - issue(email, t)          : OTP 코드를 발급한다.
 *   - verify(email, code, t)   : 코드가 맞으면 true.
 *   - signup(email, code, t)   : 검증을 통과하면 가입시키고 true.
 *   - created()                : 가입된 사용자 모음을 돌려준다.
 *
 * 인터페이스 주석에 따라 t(초)는 '만료'를 결정적으로 재현하기 위한 주입 시각이므로, 유효시간을
 * 두어 만료를 처리한다. 가입은 Set 으로 모아 같은 사용자를 두 번 넣어도 한 번만 남게 한다(멱등).
 * 다만 '오답 몇 회 후 잠금' 같은 규칙은 설명에 없어 넣지 않았다.
 */
public class MyOtp implements Otp {

    /** 발급 후 코드가 유효한 시간(초). 설명에 수치가 없어 흔한 기본값(5분)을 쓴다. */
    private static final int TTL_SECONDS = 300;

    /** 이메일별로 마지막에 발급한 코드와 발급 시각을 보관한다. */
    private record Pending(String code, int issuedAt) {}

    private final Map<String, Pending> pending = new HashMap<>();
    private final Set<String> created = new LinkedHashSet<>();

    @Override
    public String issue(String email, int t) {
        String code = generate(email, t);
        pending.put(email, new Pending(code, t));
        return code;
    }

    @Override
    public boolean verify(String email, String code, int t) {
        Pending rec = pending.get(email);
        if (rec == null) {
            return false;                       // 발급된 적 없음
        }
        if (t - rec.issuedAt() > TTL_SECONDS) {
            return false;                       // 만료
        }
        return rec.code().equals(code);         // 코드 일치
    }

    @Override
    public boolean signup(String email, String code, int t) {
        if (!verify(email, code, t)) {
            return false;
        }
        created.add(email);                     // Set 이라 중복 가입은 자동으로 무시된다(멱등)
        return true;
    }

    @Override
    public Collection<String> created() {
        return created;
    }

    /** (email, t) 로부터 결정적으로 6자리 코드를 만든다 — 같은 입력이면 같은 코드. */
    private static String generate(String email, int t) {
        int n = Math.floorMod(email.hashCode() * 31 + t, 1_000_000);
        return String.format("%06d", n);
    }
}
