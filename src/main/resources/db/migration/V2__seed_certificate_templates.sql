-- =============================================================================
-- V2: Seed All 15 Predefined College Certificate Types & Templates (Read-Only)
-- =============================================================================

INSERT INTO certificate_types (code, name, short_description, category, display_order) VALUES
('BONAFIDE', 'Bonafide Certificate', 'Certifies that the student is a bonafide student of the institution for the current academic year.', 'General', 1),
('COURSE_COMPLETION', 'Course Completion Certificate', 'Certifies that the student has successfully completed the prescribed academic programme.', 'Academic', 2),
('CHARACTER', 'Character Certificate', 'Attests to the moral character and integrity of the student during their stay at the college.', 'Conduct', 3),
('CONDUCT', 'Conduct Certificate', 'Certifies the student''s general conduct, discipline, and adherence to institutional rules.', 'Conduct', 4),
('TRANSFER', 'Transfer Certificate', 'Official certificate issued when a student leaves or transfers from the institution.', 'Official', 5),
('COURSE_PURSUING', 'Course Pursuing Certificate', 'Confirms that the student is currently enrolled and actively pursuing their degree.', 'Academic', 6),
('MEDIUM_OF_INSTRUCTION', 'Medium of Instruction Certificate', 'Certifies that English was the official medium of instruction throughout the programme.', 'Academic', 7),
('ENGLISH_PROFICIENCY', 'English Proficiency Certificate', 'Confirms the student''s proficiency in written and spoken English for academic or visa use.', 'Language', 8),
('NO_DUE', 'No Due Certificate', 'Confirms that the student has cleared all academic, library, hostel, and fee obligations.', 'Clearance', 9),
('INTERNSHIP_PERMISSION', 'Internship Permission Certificate', 'Grants formal institutional permission for the student to undertake an industrial internship.', 'Internship', 10),
('INTERNSHIP_COMPLETION', 'Internship Completion Certificate', 'Acknowledges successful completion of the approved industrial internship by the student.', 'Internship', 11),
('ATTENDANCE', 'Attendance Certificate', 'Certifies the student''s recorded attendance percentage during a specified semester or period.', 'Academic', 12),
('FEE_PAYMENT', 'Fee Payment Certificate', 'Confirms tuition and academic fee payments made by the student for a specified period.', 'Finance', 13),
('ACADEMIC_PERFORMANCE', 'Academic Performance Certificate', 'Summarizes the student''s cumulative academic standing, CGPA, and examination performance.', 'Academic', 14),
('STUDENT_ID', 'Student Identification Certificate', 'Official letter verifying the student''s identity and active enrollment with the college.', 'General', 15);

-- 1. Bonafide Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_BONAFIDE', 'BONAFIDE CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) is a bonafide student of this institution, currently studying in <strong>{{academicYear}}</strong> of the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> during the academic session <strong>{{academicSession}}</strong>.</p><p>This certificate is issued on the student''s request for the purpose of <strong>{{purpose}}</strong>.</p><p>{{additionalDetails}}</p>',
'[{"key":"academicSession","label":"Academic Session","type":"text","required":true,"placeholder":"e.g., 2025-2026"},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., Bank Account / Passport / Scholarship"},{"key":"additionalDetails","label":"Additional Details (Optional)","type":"textarea","required":false,"placeholder":"Any extra institutional reference"}]',
'This certificate is valid only for the purpose stated above.'
FROM certificate_types WHERE code = 'BONAFIDE';

-- 2. Course Completion Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_COURSE_COMPLETION', 'COURSE COMPLETION CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) was a regular student of the Department of <strong>{{department}}</strong> from <strong>{{admissionYear}}</strong> to <strong>{{completionYear}}</strong> and has successfully completed all requirements of the <strong>{{course}}</strong> programme.</p><p>Final Result / Classification: <strong>{{resultClass}}</strong>. Date of Completion: <strong>{{completionDate}}</strong>.</p><p>We wish the student continued success in all future academic and professional endeavours.</p>',
'[{"key":"completionYear","label":"Year of Completion","type":"number","required":true,"placeholder":"e.g., 2026"},{"key":"completionDate","label":"Completion Date","type":"date","required":true},{"key":"resultClass","label":"Result / Classification","type":"text","required":true,"placeholder":"e.g., First Class with Distinction"}]',
'Issued pending or following final convocation verification by the Controller of Examinations.'
FROM certificate_types WHERE code = 'COURSE_COMPLETION';

-- 3. Character Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_CHARACTER', 'CHARACTER CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>), a student of the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> during the period <strong>{{periodFrom}}</strong> to <strong>{{periodTo}}</strong>, is well known to the faculty and administration.</p><p>To the best of our knowledge and institutional records, the student bears a <strong>{{characterRating}}</strong> moral character and integrity.</p><p>Purpose of Issue: <strong>{{purpose}}</strong>.</p>',
'[{"key":"periodFrom","label":"Period From","type":"text","required":true,"placeholder":"e.g., July 2024"},{"key":"periodTo","label":"Period To","type":"text","required":true,"placeholder":"e.g., May 2026"},{"key":"characterRating","label":"Character Assessment","type":"select","required":true,"options":["Exemplary","Very Good","Good","Satisfactory"]},{"key":"purpose","label":"Purpose of Issue","type":"text","required":true,"placeholder":"e.g., Higher Studies / Employment"}]',
'Issued based on official disciplinary and faculty records.'
FROM certificate_types WHERE code = 'CHARACTER';

-- 4. Conduct Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_CONDUCT', 'CONDUCT CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) pursued the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> from <strong>{{periodFrom}}</strong> to <strong>{{periodTo}}</strong>.</p><p>During the period of study at this institution, the student''s general conduct, discipline, and adherence to college regulations were found to be <strong>{{conductGrade}}</strong>.</p><p>Remarks: {{remarks}}</p>',
'[{"key":"periodFrom","label":"Period From","type":"text","required":true,"placeholder":"e.g., 2024"},{"key":"periodTo","label":"Period To","type":"text","required":true,"placeholder":"e.g., 2026"},{"key":"conductGrade","label":"Conduct Rating","type":"select","required":true,"options":["Exemplary","Very Good","Good","Satisfactory"]},{"key":"remarks","label":"Additional Remarks (Optional)","type":"textarea","required":false,"placeholder":"No adverse disciplinary record."}]',
'Valid for academic, employment, and official verification purposes.'
FROM certificate_types WHERE code = 'CONDUCT';

-- 5. Transfer Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_TRANSFER', 'TRANSFER CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) was admitted to the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> in the year <strong>{{admissionYear}}</strong> and left the institution on <strong>{{dateOfLeaving}}</strong>.</p><p>All college dues have been settled: <strong>{{duesCleared}}</strong>. Reason for Leaving: <strong>{{reasonForLeaving}}</strong>. Last Semester / Class Attended: <strong>{{lastClassAttended}}</strong>.</p><p>General Conduct: <strong>{{conductStatus}}</strong>.</p>',
'[{"key":"dateOfLeaving","label":"Date of Leaving","type":"date","required":true},{"key":"lastClassAttended","label":"Last Class / Semester Attended","type":"text","required":true,"placeholder":"e.g., IV Semester MCA"},{"key":"reasonForLeaving","label":"Reason for Leaving","type":"text","required":true,"placeholder":"e.g., Course Completed / Personal Transfer"},{"key":"duesCleared","label":"All Dues Cleared","type":"select","required":true,"options":["Yes","No"]},{"key":"conductStatus","label":"Conduct Status","type":"select","required":true,"options":["Good","Very Good","Exemplary","Satisfactory"]}]',
'No duplicate Transfer Certificate is issued without a formal affidavit and administrative approval.'
FROM certificate_types WHERE code = 'TRANSFER';

-- 6. Course Pursuing Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_COURSE_PURSUING', 'COURSE PURSUING CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) is presently enrolled and actively pursuing the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> (Year/Semester: <strong>{{currentSemester}}</strong>).</p><p>The expected year/month of course completion is <strong>{{expectedCompletion}}</strong>.</p><p>This certificate is issued upon request for <strong>{{purpose}}</strong>.</p>',
'[{"key":"currentSemester","label":"Current Semester / Year","type":"text","required":true,"placeholder":"e.g., 3rd Semester / 2nd Year"},{"key":"expectedCompletion","label":"Expected Completion","type":"text","required":true,"placeholder":"e.g., May 2027"},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., Education Loan / Visa / Fellowship"}]',
'Valid for the current academic semester only.'
FROM certificate_types WHERE code = 'COURSE_PURSUING';

-- 7. Medium of Instruction Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_MEDIUM_OF_INSTRUCTION', 'MEDIUM OF INSTRUCTION CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) studied in the <strong>{{course}}</strong> programme under the Department of <strong>{{department}}</strong> (Batch: <strong>{{batch}}</strong>).</p><p>Throughout the entire duration of the programme, the official medium of instruction, coursework, assignments, and examinations was strictly <strong>English</strong>.</p><p>Issued for the purpose of <strong>{{purpose}}</strong>.</p>',
'[{"key":"batch","label":"Academic Batch","type":"text","required":true,"placeholder":"e.g., 2024-2026"},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., University Admission / Credential Evaluation"}]',
'Certified as per the official curriculum regulations of the institution.'
FROM certificate_types WHERE code = 'MEDIUM_OF_INSTRUCTION';

-- 8. English Proficiency Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_ENGLISH_PROFICIENCY', 'ENGLISH PROFICIENCY CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>), enrolled in the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> (Batch: <strong>{{batch}}</strong>), completed all academic instruction, written examinations, presentations, and project work in the English language.</p><p>The student possesses <strong>{{proficiencyLevel}}</strong> proficiency in reading, writing, speaking, and comprehending English, and is well equipped to pursue academic or professional assignments conducted in English.</p><p>Purpose: <strong>{{purpose}}</strong>.</p>',
'[{"key":"batch","label":"Academic Batch","type":"text","required":true,"placeholder":"e.g., 2024-2026"},{"key":"proficiencyLevel","label":"Proficiency Level","type":"select","required":true,"options":["Fluent / Advanced","Proficient","Competent"]},{"key":"purpose","label":"Purpose / Target Institution","type":"text","required":true,"placeholder":"e.g., Postgraduate Application / Visa"}]',
'Issued on the basis of English-medium academic assessment records.'
FROM certificate_types WHERE code = 'ENGLISH_PROFICIENCY';

-- 9. No Due Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_NO_DUE', 'NO DUE CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) of the <strong>{{course}}</strong> programme, Department of <strong>{{department}}</strong>, has cleared all financial, academic, library, laboratory, and hostel dues as of <strong>{{clearanceDate}}</strong>.</p><p>Clearance Scope: <strong>{{clearanceScope}}</strong>. Hostel Resident: <strong>{{hostelStatus}}</strong>.</p><p>There are no pending obligations payable by the student to the institution.</p>',
'[{"key":"clearanceDate","label":"Clearance Date","type":"date","required":true},{"key":"clearanceScope","label":"Clearance Scope","type":"text","required":true,"placeholder":"e.g., Accounts, Library, Lab, Department"},{"key":"hostelStatus","label":"Hostel Status","type":"select","required":true,"options":["Hostel Resident - Cleared","Day Scholar - Not Applicable"]}]',
'Subject to verification against the latest institutional accounts ledger.'
FROM certificate_types WHERE code = 'NO_DUE';

-- 10. Internship Permission Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_INTERNSHIP_PERMISSION', 'INTERNSHIP PERMISSION CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) is a bonafide student of the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> (<strong>{{academicYear}}</strong>).</p><p>The institution has no objection and grants formal permission to the student to undertake an industrial internship at <strong>{{organizationName}}</strong> in the domain of <strong>{{internshipDomain}}</strong> from <strong>{{startDate}}</strong> to <strong>{{endDate}}</strong>.</p><p>We request the host organization to extend necessary guidance and provide an internship completion certificate upon successful completion.</p>',
'[{"key":"organizationName","label":"Host Organization Name","type":"text","required":true,"placeholder":"e.g., Acme Software Solutions Pvt. Ltd."},{"key":"internshipDomain","label":"Internship Role / Domain","type":"text","required":true,"placeholder":"e.g., Full Stack Web Development"},{"key":"startDate","label":"Start Date","type":"date","required":true},{"key":"endDate","label":"End Date","type":"date","required":true}]',
'The student is required to adhere to both institutional and host organization guidelines.'
FROM certificate_types WHERE code = 'INTERNSHIP_PERMISSION';

-- 11. Internship Completion Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_INTERNSHIP_COMPLETION', 'INTERNSHIP COMPLETION CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) of the <strong>{{course}}</strong> programme, Department of <strong>{{department}}</strong>, has successfully completed an approved internship at <strong>{{organizationName}}</strong> on the project titled <strong>"{{projectTitle}}"</strong> from <strong>{{startDate}}</strong> to <strong>{{endDate}}</strong>.</p><p>The internship report and evaluation have been reviewed and formally accepted by the Department.</p>',
'[{"key":"organizationName","label":"Host Organization Name","type":"text","required":true,"placeholder":"e.g., Acme Software Solutions Pvt. Ltd."},{"key":"projectTitle","label":"Project / Assignment Title","type":"text","required":true,"placeholder":"e.g., Cloud Certificate Verification Portal"},{"key":"startDate","label":"Start Date","type":"date","required":true},{"key":"endDate","label":"End Date","type":"date","required":true}]',
'Accepted toward the academic curriculum requirements.'
FROM certificate_types WHERE code = 'INTERNSHIP_COMPLETION';

-- 12. Attendance Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_ATTENDANCE', 'ATTENDANCE CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) of the <strong>{{course}}</strong> programme, Department of <strong>{{department}}</strong>, has recorded an overall attendance of <strong>{{attendancePercentage}}%</strong> during <strong>{{periodLabel}}</strong>.</p><p>Total Working Days / Sessions: <strong>{{totalDays}}</strong> | Days / Sessions Attended: <strong>{{attendedDays}}</strong>.</p><p>Issued for the purpose of <strong>{{purpose}}</strong>.</p>',
'[{"key":"periodLabel","label":"Semester / Period","type":"text","required":true,"placeholder":"e.g., Odd Semester 2025-2026"},{"key":"attendancePercentage","label":"Attendance Percentage","type":"number","required":true,"placeholder":"e.g., 88.5"},{"key":"totalDays","label":"Total Working Days","type":"number","required":true,"placeholder":"e.g., 90"},{"key":"attendedDays","label":"Days Attended","type":"number","required":true,"placeholder":"e.g., 80"},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., Scholarship / Exam Eligibility"}]',
'Generated from verified departmental attendance registers.'
FROM certificate_types WHERE code = 'ATTENDANCE';

-- 13. Fee Payment Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_FEE_PAYMENT', 'FEE PAYMENT CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>), enrolled in the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong>, has paid the prescribed institutional fees for the period <strong>{{feePeriod}}</strong>.</p><p>Total Amount Paid: <strong>{{amountPaid}}</strong> (Receipt Reference: <strong>{{receiptNumber}}</strong>). Date of Payment: <strong>{{paymentDate}}</strong>.</p><p>Issued for the purpose of <strong>{{purpose}}</strong>.</p>',
'[{"key":"feePeriod","label":"Academic Year / Fee Period","type":"text","required":true,"placeholder":"e.g., Academic Year 2025-2026"},{"key":"amountPaid","label":"Amount Paid (with Currency)","type":"text","required":true,"placeholder":"e.g., INR 85,000.00"},{"key":"receiptNumber","label":"Receipt Reference No.","type":"text","required":true,"placeholder":"e.g., RCPT-2026-0412"},{"key":"paymentDate","label":"Payment Date","type":"date","required":true},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., Tax Exemption / Loan Reimbursement"}]',
'Confirmed against the institutional finance office receipt records.'
FROM certificate_types WHERE code = 'FEE_PAYMENT';

-- 14. Academic Performance Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_ACADEMIC_PERFORMANCE', 'ACADEMIC PERFORMANCE CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong> (Registration No: <strong>{{registrationNumber}}</strong>) is pursuing/completed the <strong>{{course}}</strong> programme in the Department of <strong>{{department}}</strong> (Academic Year: <strong>{{academicYear}}</strong>).</p><p>As per official examination records up to <strong>{{upToSemester}}</strong>, the student has secured a Cumulative Grade Point Average (CGPA) of <strong>{{cgpa}}</strong> (Equivalent Percentage: <strong>{{percentage}}%</strong>) with classification <strong>{{standing}}</strong>.</p><p>Purpose of Issue: <strong>{{purpose}}</strong>.</p>',
'[{"key":"upToSemester","label":"Evaluated Up To Semester","type":"text","required":true,"placeholder":"e.g., Semester III"},{"key":"cgpa","label":"CGPA (out of 10)","type":"number","required":true,"placeholder":"e.g., 8.75"},{"key":"percentage","label":"Equivalent Percentage","type":"number","required":true,"placeholder":"e.g., 83.1"},{"key":"standing","label":"Academic Standing","type":"text","required":true,"placeholder":"e.g., First Class with Distinction"},{"key":"purpose","label":"Purpose of Certificate","type":"text","required":true,"placeholder":"e.g., Merit Scholarship / Internship"}]',
'Final grades are subject to official university mark statements.'
FROM certificate_types WHERE code = 'ACADEMIC_PERFORMANCE';

-- 15. Student Identification Certificate
INSERT INTO certificate_templates (certificate_type_id, template_code, heading, body_template, fields_schema_json, footer_note)
SELECT id, 'TPL_STUDENT_ID', 'STUDENT IDENTIFICATION CERTIFICATE',
'<p>This is to certify that <strong>{{studentName}}</strong>, bearing Registration Number <strong>{{registrationNumber}}</strong>, is a legitimately enrolled student of <strong>{{collegeName}}</strong> in the Department of <strong>{{department}}</strong>, pursuing the <strong>{{course}}</strong> programme (Admission Year: <strong>{{admissionYear}}</strong>, Current Year: <strong>{{academicYear}}</strong>).</p><p>Residential Address / Reference: <strong>{{addressReference}}</strong>.</p><p>This identification certificate is issued for the purpose of <strong>{{purpose}}</strong>.</p>',
'[{"key":"addressReference","label":"Address / ID Reference","type":"text","required":true,"placeholder":"e.g., City / Postal Address"},{"key":"purpose","label":"Purpose of Issue","type":"text","required":true,"placeholder":"e.g., Bank KYC / Travel Concession / Exam ID"}]',
'To be read alongside the official institutional records.'
FROM certificate_types WHERE code = 'STUDENT_ID';
