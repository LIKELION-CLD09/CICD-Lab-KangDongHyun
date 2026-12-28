import React from "react";
import { api } from "../lib/api";
export default function Header({ user, admin, nav, action, setUser, go }) {
  return (
    <header>
      <strong>LIONTECH</strong>
      <nav>
        {nav("홈", "home")}
        {nav("자원 찾기", "resources")}
        {nav("내 예약", "mine")}
        {admin && (
          <>
            {nav("전체 예약", "queue")}
            {nav("자원 관리", "manage")}
          </>
        )}
      </nav>
      <span>{user.name}</span>
      {action("로그아웃", async () => {
        await api("/auth/logout", "POST");
        setUser(null);
        go("login");
      })}
    </header>
  );
}
