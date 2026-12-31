-- Development sample data. Run once, after schema.sql, on an empty database.
-- Demo passwords (development only): admin / Admin@123, pharmacist / Pharma@123, cashier / Cashier@123
USE pharmacy_db;
START TRANSACTION;

INSERT INTO users (user_id, full_name, username, password_hash, role, email, phone) VALUES
 (1,'System Administrator','admin',     'pbkdf2$600000$dwx16SAM+8YjQFC/8iii3w==$vbwMQgA57LfmiFk/4psC3+Rxiecvy0pa8s1Is0rZdIo=',  'ADMINISTRATOR','admin@pharmacy.test','0110000001'),
 (2,'Nimal Perera',        'pharmacist','pbkdf2$600000$KQRDbx6oTgSqiTvUGmOhCA==$kF3+92bbbceVC4VM6bdfttKpQBENd3krBLHdd/KCKjY=', 'PHARMACIST',   'nimal@pharmacy.test','0110000002'),
 (3,'Kamala Silva',        'cashier',   'pbkdf2$600000$b9mBiAzWjHmNbFuvynHiHg==$M8aCY8SFC0AznLIXuQjJw0pFPwLP/uBXOZRX8VuVTkU=','CASHIER',      'kamala@pharmacy.test','0110000003');

INSERT INTO category (category_id, category_name, description) VALUES
 (1,'Analgesics','Pain and fever relief'), (2,'Antibiotics','Bacterial infections'), (3,'Antidiabetics','Blood sugar control');

INSERT INTO supplier (supplier_id, supplier_name, contact_person, address, phone, email) VALUES
 (1,'Sample Pharma Distributors','A. Fernando','Colombo','0110000010','orders@sample.test');

INSERT INTO customer (customer_id, full_name, phone, dob, address) VALUES
 (1,'Sample Customer','0770000000','1990-05-14','Kandy');

INSERT INTO medicine (medicine_id, category_id, medicine_code, brand_name, generic_name, strength, manufacturer,
  unit_price, reorder_level, requires_prescription, form, mg_per_tablet, coating_type, volume_ml, concentration, dosage_ml, route) VALUES
 (1,1,'MED001','Panadol','Paracetamol','500mg','GSK',5.00,100,FALSE,'TABLET',500,'Film',NULL,NULL,NULL,NULL),
 (2,2,'MED002','Amoxil','Amoxicillin','125mg/5ml','GSK',450.00,10,TRUE,'SYRUP',NULL,NULL,100,'125mg/5ml',NULL,NULL),
 (3,3,'MED003','Actrapid','Insulin','100IU/ml','Novo Nordisk',1800.00,5,TRUE,'INJECTION',NULL,NULL,NULL,NULL,10.00,'Subcutaneous');

INSERT INTO purchase_order (po_id, supplier_id, created_by, order_date, expected_date, total_cost, status) VALUES
 (1,1,2,CURRENT_DATE - INTERVAL 30 DAY, CURRENT_DATE - INTERVAL 23 DAY, 11300.00,'RECEIVED');
INSERT INTO purchase_order_item (po_id, medicine_id, quantity_ordered, unit_cost) VALUES
 (1,1,500,3.00), (1,2,20,350.00), (1,3,2,1400.00);

INSERT INTO stock_batch (batch_id, medicine_id, supplier_id, batch_number, expiry_date, quantity_received, cost_price, quantity_remaining) VALUES
 (1,1,1,'PAN-A1',CURRENT_DATE + INTERVAL 45 DAY, 200,3.00,  190),
 (2,1,1,'PAN-A2',CURRENT_DATE + INTERVAL 400 DAY,300,3.00,  300),
 (3,2,1,'AMX-B1',CURRENT_DATE + INTERVAL 200 DAY, 20,350.00, 19),
 (4,3,1,'INS-C1',CURRENT_DATE + INTERVAL 150 DAY,  2,1400.00, 2);

INSERT INTO prescription (prescription_id, customer_id, registered_by, verified_by, doctor_name, doctor_reg_no, prescription_date, status) VALUES
 (1,1,3,2,'Dr. Jayasinghe','SLMC-0000',CURRENT_DATE,'DISPENSED');
INSERT INTO prescription_item (prescription_id, medicine_id, quantity, dosage_instructions) VALUES
 (1,2,1,'5ml three times a day');

INSERT INTO sale (sale_id, cashier_id, customer_id, prescription_id, subtotal, discount, total, payment_method) VALUES
 (1,3,1,1,500.00,0,500.00,'CASH');
INSERT INTO sale_item (sale_item_id, sale_id, medicine_id, batch_id, quantity, unit_price) VALUES
 (1,1,1,1,10,5.00), (2,1,2,3,1,450.00);

INSERT INTO sales_return (sale_id, sale_item_id, quantity, reason, requested_by, refund_amount) VALUES
 (1,1,2,'Customer bought extra',3,10.00);

INSERT INTO audit_log (user_id, action, details) VALUES (1,'SEED','Sample data loaded');
COMMIT;
