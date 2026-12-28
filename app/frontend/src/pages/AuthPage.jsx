import React from "react";
import { api } from "../lib/api";
import Field from "../components/Field";
export default function AuthPage({ route, form, busy, setUser, go }) {
  return (
    <div className="login">
      <section className="brand">
        <strong>LIONTECH</strong>
        <h1>
          회의실과
          <br />
          공용 장비 예약
        </h1>
        라이온테크 사내 예약 서비스
      </section>
      <form
        onSubmit={form(async (v) => {
          if (route === "signup") {
            await api("/auth/signup", "POST", v);
            go("login");
          } else {
            setUser(await api("/auth/login", "POST", v));
            go("home");
          }
        })}
      >
        <h1>{route === "login" ? "로그인" : "직원 계정 만들기"}</h1>
        <Field label="이메일" name="email" type="email" />
        <Field label="비밀번호" name="password" type="password" />
        {route === "signup" && <Field name="name" label="이름" />}
        <button disabled={busy}>
          {" "}
          {route === "login" ? "로그인" : "가입하기"}{" "}
        </button>
        <button
          type="button"
          className="light"
          onClick={() => go(route === "login" ? "signup" : "login")}
        >
          {route === "login" ? "직원 계정 만들기" : "로그인으로 돌아가기"}
        </button>
      </form>
    </div>
  );
}
