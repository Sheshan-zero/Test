-- Phase 5: Advanced Manufacturing Features (Work Centers, Routings, Shop Floor Control)

-- 1. Work Center Table
CREATE SEQUENCE work_center_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE work_center (
    work_center_id NUMBER PRIMARY KEY,
    name VARCHAR2(100) NOT NULL,
    cost_per_hour NUMBER(10, 2) DEFAULT 0,
    capacity_hours_per_day NUMBER(5, 2) DEFAULT 8,
    status VARCHAR2(50) DEFAULT 'Active',
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Routing Table
CREATE SEQUENCE routing_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE routing (
    routing_id NUMBER PRIMARY KEY,
    finished_product_item_id NUMBER NOT NULL,
    name VARCHAR2(100) NOT NULL,
    version VARCHAR2(20) DEFAULT '1.0',
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_routing_item FOREIGN KEY (finished_product_item_id) REFERENCES item(item_id)
);

-- 3. Routing Operation Table
CREATE SEQUENCE routing_operation_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE routing_operation (
    operation_id NUMBER PRIMARY KEY,
    routing_id NUMBER NOT NULL,
    work_center_id NUMBER NOT NULL,
    sequence_number NUMBER NOT NULL,
    operation_name VARCHAR2(100) NOT NULL,
    setup_time_minutes NUMBER(10, 2) DEFAULT 0,
    run_time_minutes NUMBER(10, 2) DEFAULT 0,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_op_routing FOREIGN KEY (routing_id) REFERENCES routing(routing_id) ON DELETE CASCADE,
    CONSTRAINT fk_op_work_center FOREIGN KEY (work_center_id) REFERENCES work_center(work_center_id)
);

-- 4. Production Operation Log Table
CREATE SEQUENCE production_operation_log_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE production_operation_log (
    log_id NUMBER PRIMARY KEY,
    production_order_id NUMBER NOT NULL,
    operation_id NUMBER NOT NULL,
    employee_id NUMBER,
    completed_quantity NUMBER(19, 4) DEFAULT 0,
    scrap_quantity NUMBER(19, 4) DEFAULT 0,
    rework_quantity NUMBER(19, 4) DEFAULT 0,
    actual_hours NUMBER(10, 2) DEFAULT 0,
    log_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_prod_order FOREIGN KEY (production_order_id) REFERENCES productionorder(production_order_id) ON DELETE CASCADE,
    CONSTRAINT fk_log_operation FOREIGN KEY (operation_id) REFERENCES routing_operation(operation_id),
    CONSTRAINT fk_log_employee FOREIGN KEY (employee_id) REFERENCES employee(employee_id)
);
