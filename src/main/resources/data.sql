insert into term (term_id, tyear, semester, add_date, add_deadline, drop_deadline, start_date, end_date) values                          
  (9, 2025, 'Spring', '2024-11-01', '2025-04-30', '2025-04-30', '2025-01-15', '2025-05-17'),                                               
  (10, 2025, 'Fall',  '2025-04-01', '2025-09-30', '2025-09-30', '2025-08-20', '2025-12-17'),                                               
  (11, 2026, 'Spring', '2025-11-01', '2026-04-30', '2026-04-30', '2026-01-15', '2026-05-17'),                                              
  (12, 2026, 'Fall',   '2026-04-01', '2026-09-30', '2026-09-30', '2026-08-20', '2026-12-17'),                                              
  (13, 2027, 'Spring', '2026-11-01', '2027-04-30', '2027-04-30', '2027-01-15', '2027-05-17'),                                              
  (14, 2027, 'Fall',   '2027-04-01', '2027-09-30', '2027-09-30', '2027-08-20', '2027-12-17');                                              
                                                                                                                                           
  insert into user_table (id, name, email, password, type) values                                                                          
  (1, 'admin', 'admin@csumb.edu', '$2a$10$IYTgKSbzbKuxCJ3c/Avts.KnU0Et.gsNS2XsJ3XwST1ULaSx4.HYa', 'ADMIN'),                                
  (2, 'sam', 'sam@csumb.edu', '$2a$10$OR1BfBomJdpSFLVxzdDQTOCZCeyjoUgcTAr8aDLvk1fQmlvb0UTf.', 'STUDENT'),                                  
  (3, 'ted', 'ted@csumb.edu', '$2a$10$Op2mZVSzZEt4Vjcq1UMPpO7dKTcpvBkS7892dm4oCCNhKiaiA9Cb6', 'INSTRUCTOR'),                               
  (4, 'sama', 'sama@csumb.edu', '$2a$10$Hto1KWnTD1VJ5wFWh183e..wKsKjOowuAv8xRV7vRsCvakXfZ5G6q', 'STUDENT'),                                
  (5, 'samb', 'samb@csumb.edu', '$2a$10$Bo7lDQruXV/cqiybOAQQA.Txox2K.4GrCQj1hvQpUufOwQLxypDPS', 'STUDENT'),                                
  (6, 'samc', 'samc@csumb.edu', '$2a$10$B9TZR5QZ9baRluQaULA3/uQbMQ8qaqjPQvDQ4iFDRUnSj/JxP/lXa', 'STUDENT');                                
                                                                                                                                           
  insert into course values                                                                                                                
  ('cst336', 'Internet Programming', 4),                                                                                                   
  ('cst334', 'Operating Systems', 4),                                                                                                      
  ('cst363', 'Introduction to Database', 4),                                                                                               
  ('cst489', 'Software Engineering', 4),                                                                                                   
  ('cst499', 'Capstone', 4),                                                                                                               
  ('cst599', 'Selected Topics in Computer Science', 4);                                                                                    
                                                                                                                                           
  insert into section (section_no, course_id, section_id, term_id, building, room, times, instructor_email) values                         
  (1, 'cst489', 1, 12, '90', 'B104', 'W F 10-11', 'ted@csumb.edu'),                                                                        
  (2, 'cst599', 1, 10, '52', 'e200', 'm w 2-3', 'ted@csumb.edu');                                                                          
                                                                                                                                           
  insert into enrollment (enrollment_id, grade, section_no, user_id) values                                                                
  (1, null, 2, 4),                                                                                                                         
  (2, null, 2, 5),                                                                                                                         
  (3, null, 2, 6);