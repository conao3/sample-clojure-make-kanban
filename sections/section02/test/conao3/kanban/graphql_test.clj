(ns conao3.kanban.graphql-test
  (:require
   [clojure.data.json :as json]
   [clojure.java.io :as io]
   [clojure.test :as t]
   [com.stuartsierra.component :as component]
   [conao3.kanban.system :as c.system]
   [honey.sql :as sql]
   [honey.sql.helpers :as h]
   [next.jdbc :as jdbc]))

(def system nil)

(defn system-fixture [f]
  (alter-var-root #'system (constantly (-> (c.system/new-system :test) (dissoc :server))))
  (alter-var-root #'system component/start-system)
  (f)
  (alter-var-root #'system component/stop-system)
  (alter-var-root #'system (constantly nil)))

(defn clean-db-fixture [f]
  (let [db (-> system :db :db)]
    (jdbc/execute! db (sql/format (h/truncate :task :restart-identity)))
    (f)
    (jdbc/execute! db (sql/format (h/truncate :task :restart-identity)))))

(t/use-fixtures :once system-fixture)
(t/use-fixtures :each clean-db-fixture)

(defn- execute
  ([query] (execute query {}))
  ([query variables]
   (-> ((-> system :app :app)
        {:request-method :post
         :uri "/api/graphql"
         :headers {"content-type" "application/json"
                   "accept" "application/json"}
         :body (-> {:query query :variables variables}
                   json/write-str
                   .getBytes
                   io/input-stream)})
       (update :body #(-> % slurp (json/read-str :key-fn keyword)))
       (select-keys [:status :body]))))

(defn- create-task [title status]
  (-> (execute "
mutation createTask($title: String!, $status: String!) {
  createTask(title: $title, status: $status) {
    id taskId title status createdAt updatedAt
  }
}"
               {:title title :status status})
      :body :data :createTask))

(t/deftest create-task-test
  (let [task (create-task "New Task" "TODO")]
    (t/is (= {:title "New Task" :status "TODO"}
             (select-keys task [:title :status])))
    (t/is (uuid? (parse-uuid (:taskId task))))
    (t/is (= (str "Task:" (:taskId task)) (:id task)))
    (t/is (string? (:createdAt task)))
    (t/is (string? (:updatedAt task)))))

(t/deftest tasks-test
  (let [task1 (create-task "Task 1" "TODO")
        task2 (create-task "Task 2" "DONE")]
    (t/is (= {:status 200 :body {:data {:tasks [task2 task1]}}}
             (execute "{ tasks { id taskId title status createdAt updatedAt } }")))))

(t/deftest task-test
  (let [task (create-task "Test Task" "TODO")]
    (t/is (= {:status 200 :body {:data {:task task}}}
             (execute "
query task($taskId: String!) {
  task(taskId: $taskId) { id taskId title status createdAt updatedAt }
}"
                      {:taskId (:taskId task)})))))

(t/deftest task-not-found-test
  (t/is (= {:status 200 :body {:data {:task nil}}}
           (execute "{ task(taskId: \"00000000-0000-0000-0000-000000000000\") { id taskId } }"))))

(t/deftest tasks-by-status-test
  (let [task1 (create-task "Task 1" "TODO")
        _task2 (create-task "Task 2" "DONE")
        task3 (create-task "Task 3" "TODO")]
    (t/is (= {:status 200 :body {:data {:tasksByStatus [task3 task1]}}}
             (execute "
query tasksByStatus($status: String!) {
  tasksByStatus(status: $status) { id taskId title status createdAt updatedAt }
}"
                      {:status "TODO"})))))

(t/deftest update-task-test
  (let [task (create-task "Original" "TODO")]
    (t/is (= {:status 200
              :body {:data {:updateTask {:taskId (:taskId task)
                                         :title "Original"
                                         :status "DOING"}}}}
             (execute "
mutation updateTask($taskId: String!, $status: String!) {
  updateTask(taskId: $taskId, status: $status) { taskId title status }
}"
                      {:taskId (:taskId task) :status "DOING"})))))

(t/deftest delete-task-test
  (let [task (create-task "To Delete" "DONE")]
    (t/is (= {:status 200 :body {:data {:deleteTask {:taskId (:taskId task)}}}}
             (execute "
mutation deleteTask($taskId: String!) {
  deleteTask(taskId: $taskId) { taskId }
}"
                      {:taskId (:taskId task)})))
    (t/is (= {:status 200 :body {:data {:tasks []}}}
             (execute "{ tasks { id } }")))))

(t/deftest unknown-field-test
  (let [response (execute "{ tasks { unknown } }")]
    (t/is (= 400 (:status response)))
    (t/is (= 1 (-> response :body :errors count)))))
