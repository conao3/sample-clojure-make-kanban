(ns conao3.kanban.system-test
  (:require
   [aero.core :as aero]
   [clojure.test :as t]
   [com.stuartsierra.component :as component]
   [conao3.kanban.system :as c.system]
   [org.httpkit.server :as httpkit.server]))

(def system nil)

(defn system-fixture [f]
  (alter-var-root #'system (constantly (-> (c.system/new-system :dev) (dissoc :server))))
  (alter-var-root #'system component/start-system)
  (f)
  (alter-var-root #'system component/stop-system)
  (alter-var-root #'system (constantly nil)))

(t/use-fixtures :once system-fixture)

(t/deftest system-test
  (t/is (= {:status 200 :headers {} :body "ok"}
           ((-> system :app :app)
            {:request-method :get :uri "/api/health"}))))

(t/deftest default-port-test
  (with-redefs [aero/get-env (constantly nil)]
    (t/is (= 8090 (-> (c.system/new-system :test) :server :port)))))

(t/deftest port-env-test
  (with-redefs [aero/get-env {'PORT "0"}]
    (let [system (component/start-system (c.system/new-system :test))]
      (try
        (let [port (-> system :server :server httpkit.server/server-port)]
          (t/is (= "ok" (slurp (format "http://localhost:%d/api/health" port)))))
        (finally
          (component/stop-system system))))))
