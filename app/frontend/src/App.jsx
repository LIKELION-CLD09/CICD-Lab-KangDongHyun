import React, { useState, useEffect } from "react";
import { api } from "./lib/api";
import { types } from "./lib/domain";
import Header from "./components/Header";
import AuthPage from "./pages/AuthPage";
import HomePage from "./pages/HomePage";
import ListFilters from "./components/ListFilters";
import ResultList from "./components/ResultList";
import BookingPage from "./pages/BookingPage";
import ReservationDetail from "./pages/ReservationDetail";
import ResourceForm from "./pages/ResourceForm";
import ResourceOperations from "./pages/ResourceOperations";
export default function App() {
  const [user, setUser] = useState(null),
    [route, setRoute] = useState("loading"),
    [id, setId] = useState(null),
    [data, setData] = useState(null),
    [err, setError] = useState(""),
    [busy, setBusy] = useState(false),
    [query, setQuery] = useState(""),
    [page, setPage] = useState(0),
    [rev, refresh] = useState(0),
    [type, setType] = useState(types[0]);
  const admin = user?.role === "ADMIN";
  function go(r, i = null) {
    setRoute(r);
    setId(i);
    setData(null);
    setError("");
    setPage(0);
    setQuery("");
    setType(types[0]);
    refresh((v) => v + 1);
  }
  useEffect(() => {
    const end = () => {
      setUser(null);
      go("login");
    };
    window.addEventListener("session-ended", end);
    api("/auth/me")
      .then((u) => {
        setUser(u);
        go("home");
      })
      .catch(end);
    return () => window.removeEventListener("session-ended", end);
  }, []);
  const resourceList = ["resources", "manage"].includes(route),
    reservationList = ["mine", "queue"].includes(route),
    list = resourceList || reservationList;
  useEffect(() => {
    let live = true;
    const path = list
      ? (resourceList
          ? "/resources"
          : route === "queue"
            ? "/admin/reservations"
            : "/reservations") +
        "?page=" +
        page +
        "&" +
        query
      : route === "home"
        ? "/reservations?size=3"
        : ["book", "edit"].includes(route)
          ? "/resources/" + id
          : route === "detail"
            ? "/reservations/" + id
            : null;
    if (path) {
      setData(null);
      api(path)
        .then((v) => {
          if (live) {
            setData(v);
            if (v.type) setType(v.type);
          }
        })
        .catch((e) => live && setError(e.message));
    }
    return () => {
      live = false;
    };
  }, [route, id, page, query, rev]);
  async function run(fn) {
    if (busy) return;
    setBusy(true);
    setError("");
    try {
      await fn();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  function form(fn) {
    return (e) => {
      e.preventDefault();
      const v = Object.fromEntries(new FormData(e.currentTarget));
      run(() => fn(v));
    };
  }
  const action = (s, fn) => (
    <button disabled={busy} onClick={() => run(fn)}>
      {s}
    </button>
  );
  const nav = (s, r) => (
    <button className={route === r ? "selected" : ""} onClick={() => go(r)}>
      {s}
    </button>
  );
  const auth = ["login", "signup"].includes(route);

  const titles = {
    home: admin ? "관리자 홈" : "예약 홈",
    resources: "자원 찾기",
    manage: "자원 관리",
    mine: "내 예약",
    queue: "전체 예약",
    edit: "자원 정보 수정",
    create: "자원 등록",
    detail: "예약 상세",
    book: data?.name || "자원 상세",
  };
  return (
    <>
      {user && (
        <Header
          user={user}
          admin={admin}
          nav={nav}
          action={action}
          setUser={setUser}
          go={go}
        />
      )}
      <main key={route}>
        {err && (
          <aside role="alert">
            {err}{" "}
            {user && !data && (
              <button
                onClick={() => {
                  setError("");
                  refresh((v) => v + 1);
                }}
              >
                다시 조회
              </button>
            )}
          </aside>
        )}
        {auth ? (
          <AuthPage
            route={route}
            form={form}
            busy={busy}
            setUser={setUser}
            go={go}
          />
        ) : (
          <h1>{titles[route]}</h1>
        )}
        {route === "home" && <HomePage admin={admin} nav={nav} />}
        {list && (
          <ListFilters
            form={form}
            resourceList={resourceList}
            type={type}
            setType={setType}
            setQuery={setQuery}
            setPage={setPage}
            route={route}
            nav={nav}
          />
        )}
        {(list || route === "home") && (
          <ResultList
            route={route}
            list={list}
            data={data}
            page={page}
            setPage={setPage}
            go={go}
          />
        )}
        {route === "book" && data && (
          <BookingPage form={form} id={id} busy={busy} data={data} go={go} />
        )}
        {route === "detail" && data && (
          <ReservationDetail
            data={data}
            user={user}
            admin={admin}
            action={action}
            form={form}
            busy={busy}
            setData={setData}
            id={id}
          />
        )}
        {(route === "create" || (route === "edit" && data)) && (
          <ResourceForm
            form={form}
            route={route}
            type={type}
            setType={setType}
            data={data}
            id={id}
            go={go}
            busy={busy}
          />
        )}
        {route === "edit" && data && (
          <ResourceOperations
            form={form}
            id={id}
            data={data}
            go={go}
            busy={busy}
            run={run}
          />
        )}
        {!auth && !data && !err && route !== "create" && (
          <p role="status">불러오는 중…</p>
        )}
      </main>
    </>
  );
}
